package io.filmtime

import android.app.Activity
import android.content.Intent
import android.os.Bundle

// Receives the OAuth redirect so MainActivity doesn't need singleTask, which would also close an open
// Custom Tab whenever the app is relaunched from the launcher. NEW_TASK | CLEAR_TASK removes the tab and
// makes Navigation rebuild the deep link's parent back stack; without NEW_TASK it clears the back stack.
class AuthRedirectActivity : Activity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    startActivity(
      Intent(this, MainActivity::class.java)
        .setAction(Intent.ACTION_VIEW)
        .setData(intent.data)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )
    finish()
  }
}
