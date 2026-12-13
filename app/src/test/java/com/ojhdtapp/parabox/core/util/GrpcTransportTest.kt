package com.ojhdtapp.parabox.core.util

import com.ojhdtapp.parabox.protocol.v2.GetConfigSchemaRequest
import com.ojhdtapp.parabox.protocol.v2.ParaboxExtensionServiceGrpc
import io.grpc.CallOptions
import io.grpc.ManagedChannelBuilder
import io.grpc.Status
import io.grpc.StatusRuntimeException
import io.grpc.stub.ClientCalls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class GrpcTransportTest {
    @Test fun closedTransportReportsUnavailableInsteadOfCrashing() {
        // Exercise the app's network transport, not the in-process extension channel.
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            server.soTimeout = 5000
            val peer = thread(isDaemon = true) {
                server.accept().use { socket ->
                    socket.soTimeout = 5000
                    socket.getInputStream().read()
                }
            }
            val channel = ManagedChannelBuilder.forAddress("127.0.0.1", server.localPort)
                .usePlaintext().build()
            try {
                val failure = assertThrows(StatusRuntimeException::class.java) {
                    ClientCalls.blockingUnaryCall(
                        channel,
                        ParaboxExtensionServiceGrpc.getConfigSchemaMethod,
                        CallOptions.DEFAULT.withDeadlineAfter(5, TimeUnit.SECONDS),
                        GetConfigSchemaRequest.getDefaultInstance(),
                    )
                }
                assertEquals(Status.Code.UNAVAILABLE, failure.status.code)
            } finally {
                channel.shutdownNow()
                peer.join(5000)
            }
        }
    }
}
