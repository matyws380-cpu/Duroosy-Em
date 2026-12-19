package com.example.community

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject

enum class OperationType(val label: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

fun handleFirestoreError(
  error: Throwable,
  operationType: OperationType,
  path: String,
): String {
  val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
  val user = auth?.currentUser
  val payload =
    JSONObject()
      .put("error", error.message ?: error.toString())
      .put("operationType", operationType.label)
      .put("path", path)
      .put(
        "authInfo",
        JSONObject()
          .put("hasUser", user != null)
          .put("emailVerified", user?.isEmailVerified ?: false),
      )
      .toString()
  Log.e("FirestoreError", payload)
  return error.localizedMessage ?: "تعذر إتمام العملية الآن. تحقق من الاتصال وحاول مجدداً."
}
