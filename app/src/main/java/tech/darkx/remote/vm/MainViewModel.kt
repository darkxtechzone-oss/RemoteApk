package tech.darkx.remote.vm

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import tech.darkx.remote.DarkXApp
import tech.darkx.remote.data.LinkState
import tech.darkx.remote.data.TvDevice
import tech.darkx.remote.net.PairingException
import tech.darkx.remote.net.PairingSession
import tech.darkx.remote.net.RemoteProbe
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import javax.net.ssl.SSLException

enum class PairPhase { CONNECTING, ENTER_CODE, VERIFYING, FAILED }

data class PairingUi(val device: TvDevice, val phase: PairPhase, val error: String? = null)

data class UiState(
    val wifiOk: Boolean = true,
    val scanning: Boolean = false,
    val discovered: List<TvDevice> = emptyList(),
    val saved: List<TvDevice> = emptyList(),
    val links: Map<String, LinkState> = emptyMap(),
    val pairing: PairingUi? = null,
    val message: String? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as DarkXApp).container
    private val store = container.store

    private val _state = MutableStateFlow(UiState(saved = store.load()))
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var scanJob: Job? = null
    private var pairJob: Job? = null
    private var session: PairingSession? = null

    val onboardingDone: Boolean get() = store.onboardingDone
    fun completeOnboarding() { store.onboardingDone = true }
    fun consumeMessage() = _state.update { it.copy(message = null) }

    init { checkSaved() }

    // ---------- Discovery ----------

    private fun onLocalNetwork(): Boolean {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun startScan() {
        val ok = onLocalNetwork()
        _state.update { it.copy(wifiOk = ok) }
        if (!ok) {
            _state.update { it.copy(message = "Connect your phone to the same Wi-Fi as your TV first.") }
            return
        }
        scanJob?.cancel()
        _state.update { it.copy(scanning = true, discovered = emptyList()) }
        scanJob = viewModelScope.launch {
            withTimeoutOrNull(20_000) {
                merge(
                    container.nsd.discover().catch { report("Network discovery problem: ${it.message}") },
                    container.ssdp.discover().catch { report("SSDP discovery problem: ${it.message}") },
                ).collect { upsert(it) }
            }
            if (isActive) _state.update { it.copy(scanning = false) }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        _state.update { it.copy(scanning = false) }
    }

    private fun upsert(d: TvDevice) = _state.update { s ->
        val existing = s.discovered.firstOrNull { it.host == d.host }
        val keep = if (existing != null && d.type.startsWith("DIAL")) existing else d
        s.copy(discovered = (s.discovered.filter { it.host != d.host } + keep).sortedBy { it.name.lowercase() })
    }

    private fun report(msg: String) = _state.update { it.copy(message = msg) }

    // ---------- Saved devices ----------

    private fun persist(list: List<TvDevice>) {
        store.save(list)
        _state.update { it.copy(saved = list) }
    }

    fun rename(device: TvDevice, name: String) {
        val clean = name.trim().ifEmpty { return }
        persist(_state.value.saved.map { if (it.host == device.host) it.copy(name = clean) else it })
    }

    fun remove(device: TvDevice) {
        persist(_state.value.saved.filter { it.host != device.host })
        _state.update { it.copy(links = it.links - device.host) }
    }

    fun checkSaved() {
        _state.value.saved.forEach { checkOne(it) }
    }

    fun checkOne(device: TvDevice) {
        viewModelScope.launch {
            setLink(device.host, LinkState.CHECKING)
            val result = RemoteProbe.check(device.host)
            setLink(device.host, result)
        }
    }

    private fun setLink(host: String, link: LinkState) =
        _state.update { it.copy(links = it.links + (host to link)) }

    // ---------- Pairing ----------

    fun addManual(ip: String) {
        val clean = ip.trim()
        val ipv4 = Regex("^((25[0-5]|2[0-4]\\d|1?\\d?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1?\\d?\\d)$")
        if (!ipv4.matches(clean)) {
            report("Enter a valid IPv4 address, e.g. 192.168.1.50")
            return
        }
        startPairing(TvDevice(clean, "TV $clean", "Manual IP"))
    }

    fun startPairing(device: TvDevice) {
        session?.close()
        pairJob?.cancel()
        _state.update { it.copy(pairing = PairingUi(device, PairPhase.CONNECTING)) }
        val s = PairingSession(device.host, "DarkX Remote")
        session = s
        pairJob = viewModelScope.launch {
            try {
                s.begin()
                _state.update { st -> st.copy(pairing = st.pairing?.copy(phase = PairPhase.ENTER_CODE, error = null)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    fun submitCode(code: String) {
        val s = session ?: return
        val device = _state.value.pairing?.device ?: return
        _state.update { st -> st.copy(pairing = st.pairing?.copy(phase = PairPhase.VERIFYING, error = null)) }
        pairJob = viewModelScope.launch {
            try {
                s.submit(code)
                val list = _state.value.saved.filter { it.host != device.host } + device
                persist(list)
                setLink(device.host, LinkState.UNKNOWN)
                _state.update { it.copy(pairing = null, message = "Paired with ${device.name}") }
                checkOne(device)
            } catch (e: CancellationException) {
                throw e
            } catch (e: PairingException) {
                if (e.retryable) {
                    _state.update { st -> st.copy(pairing = st.pairing?.copy(phase = PairPhase.ENTER_CODE, error = e.message)) }
                } else fail(e)
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    fun cancelPairing() {
        pairJob?.cancel()
        session?.close()
        session = null
        _state.update { it.copy(pairing = null) }
    }

    private fun fail(e: Exception) {
        val host = _state.value.pairing?.device?.host ?: "the TV"
        val text = when (e) {
            is PairingException -> e.message ?: "Pairing failed."
            is ConnectException, is SocketTimeoutException, is NoRouteToHostException ->
                "Couldn't reach $host. Make sure the TV is on and on the same Wi-Fi."
            is SSLException ->
                "Secure handshake failed. This device may not support the Android TV remote service."
            else -> "Pairing failed: ${e.message ?: e.javaClass.simpleName}"
        }
        session?.close()
        _state.update { st -> st.copy(pairing = st.pairing?.copy(phase = PairPhase.FAILED, error = text)) }
    }

    override fun onCleared() {
        session?.close()
        super.onCleared()
    }
}
