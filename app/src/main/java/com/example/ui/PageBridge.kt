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

    /** [submitted] is false while the person has typed but not visibly signed in yet. */
    data class Credentials(val host: String, val login: String, val password: String, val submitted: Boolean) : PageEvent
}

private const val BRIDGE = "pwaVault"

/**
 * Watches sign-in forms. It only reports; the app decides, asks the owner, and takes the site's
 * address from the browser engine, never from the message.
 *
 * It follows what is typed rather than looking for a form, so fields inside web components and
 * sign-in buttons that submit nothing are covered too.
 */
private val SCRIPT = """
(function () {
  if (window !== window.top || window.__pwaVaultWatch) return;
  window.__pwaVaultWatch = true;
  var secret = null, password = '', login = '', reported = '';
  function send(o) { try { window.$BRIDGE.postMessage(JSON.stringify(o)); } catch (e) {} }
  function origin(e) { return (e.composedPath && e.composedPath()[0]) || e.target; }
  function shown(i) { return i.isConnected && !i.disabled && i.getClientRects().length > 0; }
  function isName(i) { return /^(text|email|tel)$/.test(i.type); }
  function read(i) {
    if (!i || i.tagName !== 'INPUT' || !i.value) return;
    // A field turned into plain text by a "show password" button is still the password
    if (i.type === 'password' || i === secret) { secret = i; password = i.value; }
    else if (isName(i) && !/search|otp|captcha/i.test(i.name + i.id + i.autocomplete)) { login = i.value; }
  }
  // Fields filled by the browser never fire an event, so look once more before reporting
  function scan() {
    var all = Array.prototype.filter.call(document.querySelectorAll('input'), shown);
    var secrets = all.filter(function (i) { return i.type === 'password' && i.value; });
    if (!secrets.length) return;
    read(secrets[secrets.length - 1]);
    all.slice(0, all.indexOf(secrets[0])).forEach(read);
  }
  function report(submitted) {
    scan();
    if (!password) {
      if (submitted && login) send({ type: 'login', login: login });
      return;
    }
    var key = login + '\n' + password + '\n' + submitted;
    if (key === reported) return;
    reported = key;
    send({ type: 'credentials', login: login, password: password, submitted: submitted });
  }
  document.addEventListener('input', function (e) { read(origin(e)); }, true);
  document.addEventListener('change', function (e) { read(origin(e)); report(false); }, true);
  document.addEventListener('submit', function () { report(true); }, true);
  document.addEventListener('keydown', function (e) {
    if (e.key === 'Enter') { read(origin(e)); report(true); }
  }, true);
  document.addEventListener('click', function (e) {
    var t = origin(e);
    var b = t && t.closest && t.closest('button, a, input[type=submit], input[type=button], [role=button]');
    if (!b) return;
    var label = ((b.innerText || b.value || '') + ' ' + (b.getAttribute('aria-label') || '')).toLowerCase();
    if (/show|hide|forgot|ჩვენება|დამალვა|დაგავიწყ|показать|скрыть|забыли/.test(label)) return;
    var submits = (b.type === 'submit' && b.form) ||
      /log ?[io]n|sign ?[iu]n|sign ?up|submit|continue|next|შესვლა|შედი|ავტორიზ|რეგისტრ|გაგრძელება|войти|вход|далее|регистрац/.test(label);
    if (submits) report(true);
  }, true);
  window.addEventListener('pagehide', function () { report(true); });
  var had = null;
  function check() {
    // The password field going away after it was filled is what signing in looks like
    if (secret && !shown(secret)) { report(true); secret = null; password = ''; }
    var has = Array.prototype.some.call(document.querySelectorAll('input[type=password]'), shown) || !!secret;
    if (has !== had) { had = has; send({ type: 'form', present: has }); }
  }
  setInterval(check, 700);
})();
""".trimIndent()

/** Reads the sign-in fields as they are now, for saving by hand. Returns "login\u0000password" or "". */
val READ_FIELDS_SCRIPT = """
(function () {
  function all(root, out) {
    Array.prototype.forEach.call(root.querySelectorAll('*'), function (e) {
      if (e.tagName === 'INPUT') out.push(e);
      if (e.shadowRoot) all(e.shadowRoot, out);
    });
    return out;
  }
  var inputs = all(document, []).filter(function (i) { return i.getClientRects().length > 0; });
  var secrets = inputs.filter(function (i) { return i.type === 'password' && i.value; });
  if (!secrets.length) return '';
  var names = inputs.slice(0, inputs.indexOf(secrets[0])).filter(function (i) {
    return /^(text|email|tel)$/.test(i.type) && i.value;
  });
  return (names.length ? names[names.length - 1].value : '') + '\u0000' + secrets[secrets.length - 1].value;
})()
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
                onEvent(PageEvent.Credentials(host, data.optString("login"), it, data.optBoolean("submitted")))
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
