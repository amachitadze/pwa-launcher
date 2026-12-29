package com.example.ui

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject

/** What the page script reports about sign-in forms. */
sealed interface PageEvent {
    /** The page shows, or no longer shows, a password field. */
    data class Form(val present: Boolean) : PageEvent

    /** Only a user name was entered so far (two-step sign-in). */
    data class Login(val host: String, val login: String) : PageEvent

    data class Credentials(val host: String, val login: String, val password: String) : PageEvent
}

private const val BRIDGE = "pwaVault"

/**
 * Watches sign-in forms. It only reports; the app decides, asks the owner, and takes the site's
 * address from the browser engine, never from the message.
 */
private val SCRIPT = """
(function () {
  if (window !== window.top || window.__pwaVaultWatch) return;
  window.__pwaVaultWatch = true;
  function send(o) { try { window.$BRIDGE.postMessage(JSON.stringify(o)); } catch (e) {} }
  function visible(i) { return !i.disabled && i.getClientRects().length > 0; }
  function inputs() { return Array.prototype.filter.call(document.querySelectorAll('input'), visible); }
  function capture() {
    var all = inputs();
    var secrets = all.filter(function (i) { return i.type === 'password' && i.value; });
    var before = secrets.length ? all.slice(0, all.indexOf(secrets[0])) : all;
    var names = before.filter(function (i) { return /^(text|email|tel)$/.test(i.type) && i.value; });
    var name = names.pop();
    if (secrets.length) {
      send({ type: 'credentials', login: name ? name.value : '', password: secrets[secrets.length - 1].value });
    } else if (name && (name.type === 'email' || /user|email|login/i.test(name.autocomplete + name.name + name.id))) {
      send({ type: 'login', login: name.value });
    }
  }
  document.addEventListener('submit', capture, true);
  document.addEventListener('keydown', function (e) { if (e.key === 'Enter') capture(); }, true);
  document.addEventListener('click', function (e) {
    var b = e.target && e.target.closest && e.target.closest('button, input[type=submit], input[type=button], [role=button]');
    if (!b) return;
    var label = (b.innerText || b.value || '').toLowerCase();
    var submits = b.type === 'submit' || /log ?in|sign ?in|sign ?up|continue|next|შესვლა|გაგრძელება|войти|далее/.test(label);
    if (submits) capture();
  }, true);
  var had = null, waiting = false;
  function check() {
    waiting = false;
    var has = inputs().some(function (i) { return i.type === 'password'; });
    if (has !== had) { had = has; send({ type: 'form', present: has }); }
  }
  function later() { if (!waiting) { waiting = true; setTimeout(check, 300); } }
  function start() {
    new MutationObserver(later).observe(document.documentElement, { childList: true, subtree: true, attributes: true });
    check();
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start); else start();
})();
""".trimIndent()

/**
 * Connects the page script to the app. Must be called before the first page loads. Does nothing on
 * a WebView too old to tell which page sent a message.
 */
@SuppressLint("RequiresFeature")
fun WebView.watchSignInForms(onEvent: (PageEvent) -> Unit) {
    if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) ||
        !WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
    ) {
        return
    }
    WebViewCompat.addWebMessageListener(this, BRIDGE, setOf("*")) { _, message, sourceOrigin, isMainFrame, _ ->
        val host = sourceOrigin.host
        if (!isMainFrame || sourceOrigin.scheme != "https" || host == null) return@addWebMessageListener
        val data = runCatching { JSONObject(message.data.orEmpty()) }.getOrNull() ?: return@addWebMessageListener
        when (data.optString("type")) {
            "form" -> onEvent(PageEvent.Form(data.optBoolean("present")))
            "login" -> onEvent(PageEvent.Login(host, data.optString("login")))
            "credentials" -> data.optString("password").takeIf { it.isNotEmpty() }?.let {
                onEvent(PageEvent.Credentials(host, data.optString("login"), it))
            }
        }
    }
    WebViewCompat.addDocumentStartJavaScript(this, SCRIPT, setOf("*"))
}

/** Sites the owner told the app never to offer saving for. */
class NeverSaveSites(context: Context) {
    private val prefs = context.getSharedPreferences("vault_sites", Context.MODE_PRIVATE)

    fun contains(host: String) = host in prefs.getStringSet("never", emptySet()).orEmpty()

    fun add(host: String) {
        prefs.edit().putStringSet("never", prefs.getStringSet("never", emptySet()).orEmpty() + host).apply()
    }
}
