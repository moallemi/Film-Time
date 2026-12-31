package io.filmtime

import android.app.Activity
import android.content.Intent
import android.os.Bundle

// Receives the OAuth redirect so MainActivity doesn't need singleTask, which would also close an open
// Custom Tab whenever the app is relaunched from the launcher. NEW_TASK | CLEAR_TASK removes the tab and
// makes Navigation rebuild the deep link's parent back stack; without NEW_TASK it clears the back stack.
// The trade-off is that a valid callback recreates MainActivity and drops its current in-app state.
class AuthRedirectActivity : Activity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // This activity is exported and can be started explicitly, bypassing the intent filter, so only a
    // real callback may clear the existing task.
    val data = intent.data?.takeIf {
      it.isHierarchical && it.scheme == "filmtime" && it.host == "trakt" && it.path == "/auth"
    }
    val isCallback = data != null &&
      (!data.getQueryParameter("code").isNullOrBlank() || !data.getQueryParameter("error").isNullOrBlank())
    if (isCallback) {
      startActivity(
        Intent(this, MainActivity::class.java)
          .setAction(Intent.ACTION_VIEW)
          .setData(data)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
      )
    }
    finish()
  }
}
