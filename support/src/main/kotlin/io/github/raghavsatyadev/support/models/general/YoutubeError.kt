package io.github.raghavsatyadev.support.models.general

import android.os.Parcelable
import androidx.annotation.Keep
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Keep
@Parcelize
@Serializable
data class YoutubeError(var error: Error = Error()) : Parcelable {
  @Keep
  @Parcelize
  @Serializable
  data class Error(
    var code: Int = 0,
    var message: String = "",
    var errors: List<ErrorItem> = emptyList(),
  ) : Parcelable {
    @Keep
    @Parcelize
    @Serializable
    data class ErrorItem(
      var message: String = "",
      var domain: String = "",
      var reason: String = "",
    ) : Parcelable
  }
}
