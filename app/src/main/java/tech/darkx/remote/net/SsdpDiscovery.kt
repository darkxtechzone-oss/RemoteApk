package tech.darkx.remote.net

import android.content.Context
import android.net.wifi.WifiManager
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import tech.darkx.remote.data.TvDevice
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException

/** SSDP / DIAL discovery: finds TVs that advertise the DIAL service on the local network. */
class SsdpDiscovery(private val context: Context) {

    fun discover(): Flow<TvDevice> = flow {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val lock = wifi.createMulticastLock("darkx-ssdp").apply {
            setReferenceCounted(false); acquire()
        }
        val socket = DatagramSocket()
        try {
            socket.soTimeout = 800
            val request = (
                "M-SEARCH * HTTP/1.1\r\n" +
                    "HOST: 239.255.255.250:1900\r\n" +
                    "MAN: \"ssdp:discover\"\r\n" +
                    "MX: 2\r\n" +
                    "ST: urn:dial-multiscreen-org:service:dial:1\r\n\r\n"
                ).toByteArray()
            val group = InetAddress.getByName("239.255.255.250")
            val end = SystemClock.elapsedRealtime() + 6000
            val seen = HashSet<String>()
            val buf = ByteArray(2048)
            var sent = 0
            while (SystemClock.elapsedRealtime() < end) {
                if (sent < 3) {
                    socket.send(DatagramPacket(request, request.size, group, 1900))
                    sent++
                }
                val host = try {
                    val p = DatagramPacket(buf, buf.size)
                    socket.receive(p)
                    p.address.hostAddress
                } catch (e: SocketTimeoutException) {
                    null
                }
                if (host != null && seen.add(host)) {
                    emit(TvDevice(host, "TV $host", "DIAL (SSDP)"))
                }
            }
        } finally {
            socket.close()
            lock.release()
        }
    }.flowOn(Dispatchers.IO)
}
