package com.taylan.evkumanda.ui.common

import androidx.annotation.StringRes
import com.taylan.evkumanda.R
import com.taylan.evkumanda.domain.transport.TransportException

/** Hataları kullanıcıya gösterilecek Türkçe metne çevirir. */
@StringRes
fun Throwable.userMessageRes(): Int = when ((this as? TransportException)?.reason) {
    TransportException.Reason.NO_IR_EMITTER -> R.string.error_no_ir_emitter
    TransportException.Reason.TRANSPORT_NOT_FOUND -> R.string.error_transport_not_found
    TransportException.Reason.TRANSPORT_UNAVAILABLE -> R.string.error_transport_unavailable
    TransportException.Reason.UNSUPPORTED_COMMAND -> R.string.error_unsupported_command
    TransportException.Reason.UNREACHABLE -> R.string.error_unreachable
    TransportException.Reason.SEND_FAILED, null -> R.string.error_send_failed
}
