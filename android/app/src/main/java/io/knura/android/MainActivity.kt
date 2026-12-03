package io.knura.android

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import android.net.Uri
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.os.Bundle
import android.os.CancellationSignal
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.Menu
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.navigation.NavigationBarView
import com.google.android.material.shape.ShapeAppearanceModel
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import io.knura.android.Ui.Companion.MATCH
import io.knura.android.Ui.Companion.WRAP
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pair with knurd, pick what to do, unlock, hold a tag to the phone. The phone only relays: knurd
 * sends each command for the tag and checks every reply, and the tag's keys never reach the phone.
 *
 * The screens are built in code with Material components ([Ui]) and redrawn from the activity's
 * state by [render]. Home, Tags, Taps and Server (Account for a hosted account) share the bottom
 * navigation bar and the Check a tap button; holding a tag happens in a bottom sheet over the page
 * it started from, and results get a page of their own.
 */
class MainActivity : Activity() {
    /** What the app can do, with knurd's name for each and the words the screens use for it. */
    private enum class Action(val api: String, val label: String, val doing: String, val short: String, val again: String) {
        PROVISION("provision", "Set up a tag", "knurd writes the keys", "Writing keys", "Set up another"),
        INFO("info", "Tag info", "knurd reads the tag", "Reading", "Read another"),
        TAP("tap", "Check a tap", "knurd checks the signature", "Checking", "Check another"),
        RESET("reset", "Reset tag", "knurd resets the keys", "Resetting", "Reset another"),
        /** A provision from the claim keys on a ready-to-use tag's claim card. */
        CLAIM("provision", "Claim a tag", "knurd swaps in your keys", "Claiming", "Claim another"),
    }

    private enum class Screen { WELCOME, PAIRING, HOME, TAGS, TAPS, SERVER, HOLD, RESULT, TAG, NOTES, WALK, SETTINGS }

    private enum class Step { PENDING, ACTIVE, DONE }

    /** What the app knows about reaching the server. */
    private enum class Link { UNKNOWN, ONLINE, OFFLINE }

    /** A result page; [neutral] for results that are neither good nor bad news, like Tag info. */
    private data class Shown(val label: String, val result: TagResults.Result, val log: String, val again: String?, val neutral: Boolean = false)

    private lateinit var ui: Ui
    private lateinit var vault: TokenVault
    private lateinit var prefs: SharedPreferences
    private lateinit var root: FrameLayout

    private val worker = Executors.newSingleThreadExecutor()
    private val tapKeys by lazy { TapKeyStore(packageManager) }
    private var nfc: NfcAdapter? = null
    private var screen = Screen.HOME
    private var topInset = 0
    private var bottomInset = 0
    private var notice: String? = null
    private var noticeBad = false

    /** What the server last told the app, kept on the phone between visits. */
    private var snapshot: Snapshot? = null
    private var link = Link.UNKNOWN
    private var linkError: String? = null
    @Volatile private var loading = false
    /**
     * The server, unlocked, for reading status, tags and taps without asking for a fingerprint each
     * time. Kept only while the app is on screen. Tag sessions still ask to unlock every time.
     */
    @Volatile private var session: KnurdClient? = null
    /** The Taps tab's filter: all, genuine or stopped. */
    private var tapFilter = 0
    /** What the Tags tab's search field holds, and the list it filters. */
    private var tagQuery = ""
    private var tagListHolder: LinearLayout? = null

    /** The tag the tag screen shows, and the tab it was opened from. */
    private var openTag: String? = null
    private var tagFrom = Screen.TAGS
    /** The app's own notifications, newest first, and the list as it was when the screen opened. */
    private var notes: List<Note> = emptyList()
    private var notesShown: List<Note> = emptyList()
    private var offlineSince: Instant? = null
    /** The first-tag walkthrough: its step (0 to 4), and whether a tag session belongs to it. */
    private var walkStep = 0
    private var walking = false
    /** Set by pairing, so the first load can offer the walkthrough when there are no tags. */
    private var offerWalk = false
    /** Opened from the Quick Settings tile or the Check a tap widget. */
    private var pendingTap = false
    private var settingsFrom = Screen.HOME

    // Pairing screen.
    private var pairStep = 1
    private var pairHosted = false
    private var pairUrl = ""

    // Tag sessions.
    private var action = Action.PROVISION
    /** Set while waiting for a tag or relaying to one. */
    @Volatile private var client: KnurdClient? = null
    @Volatile private var running: Action? = null
    /** The keys the tag has now, as knurd names them, or null when the action doesn't need it. */
    @Volatile private var from: String? = null
    /** The claim card's code while claiming a tag. */
    @Volatile private var claim: ClaimCodes.Claim? = null
    /**
     * A pack card (a claim card with no UID, for several tags) kept after a claim so "Claim next
     * tag" needs no new scan, and how many tags it has claimed. UI thread only; cleared on leaving
     * the result screen.
     */
    private var packCard: ClaimCodes.Claim? = null
    private var packClaimed = 0

    // The hold-a-tag sheet's changing parts, kept so a fold or unfold redraws it as it was, and the
    // page under it.
    private var holdUnder = Screen.HOME
    private var holdSheet: BottomSheetDialog? = null
    private var holdTitle = ""
    private var holdHint = ""
    private var holdHintBad = false
    private var holdFound = false
    private var holdTitleView: TextView? = null
    private var holdHintView: TextView? = null
    private var holdRing: PulseRing? = null

    private var shown: Shown? = null
    private var resultFelt = false
    private var logOpen = false
    /** The last result, as text for Copy details. */
    private var details = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashLog.install(this)
        ui = Ui(this)
        vault = TokenVault(this)
        prefs = getSharedPreferences("app", Context.MODE_PRIVATE)
        nfc = NfcAdapter.getDefaultAdapter(this)
        snapshot = Snapshot.fromJson(prefs.getString("snapshot", null))
        notes = Note.listFromJson(prefs.getString("notes", null))
        pendingTap = intent?.action == Widgets.ACTION_CHECK_TAP && savedInstanceState == null

        // Draw behind the status and navigation bars; the app bar and the navigation bar pad themselves.
        window.setDecorFitsSystemWindows(false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        root = FrameLayout(this)
        setContentView(root)
        root.setOnApplyWindowInsetsListener { _, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            if (bars.top != topInset || bars.bottom != bottomInset) {
                topInset = bars.top
                bottomInset = bars.bottom
                render()
            }
            insets
        }

        screen = if (vault.isPaired()) Screen.HOME else Screen.WELCOME
        render()
        if (savedInstanceState == null) tagLinkFrom(intent)?.let { onTagLink(it, launched = true) }
        CrashLog.takeLast(this)?.let {
            showResult("Knura", TagResults.Result(false, "The app crashed last time",
                "Please send this to the Knura developers. Copy details copies it.", emptyList()), it, again = null)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Folding or unfolding the phone, or a light/dark switch: the manifest keeps the activity, so redraw.
        render()
    }

    override fun onResume() {
        super.onResume()
        listenForTags()
        if (pendingTap) {
            // From the Quick Settings tile or the widget: go straight to Check a tap.
            pendingTap = false
            root.post { if (vault.isPaired() && running == null) start(Action.TAP) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Widgets.ACTION_CHECK_TAP) pendingTap = true
        tagLinkFrom(intent)?.let { onTagLink(it, launched = true) }
    }

    override fun onPause() {
        super.onPause()
        nfc?.disableReaderMode(this)
        if (running != null) {
            stop()
            showHome("Stopped: the app went to the background.")
        }
    }

    override fun onStop() {
        super.onStop()
        // Out of sight: the next look at the server asks for the fingerprint again.
        session = null
    }

    override fun onDestroy() {
        super.onDestroy()
        worker.shutdownNow()
    }

    @Deprecated("Still the simplest way to handle Back on Android 11 and 12.")
    override fun onBackPressed() {
        when (screen) {
            Screen.HOLD -> cancelHold()
            Screen.RESULT -> closeResult()
            Screen.PAIRING -> showHome(null)
            Screen.TAGS, Screen.TAPS, Screen.SERVER, Screen.NOTES -> go(Screen.HOME)
            Screen.SETTINGS -> go(settingsFrom)
            Screen.TAG -> go(tagFrom)
            Screen.WALK -> if (walkStep > 0) { walkStep--; render() } else endWalk()
            else -> @Suppress("DEPRECATION") super.onBackPressed()
        }
    }

    // ---------------------------------------------------------------- drawing

    private val wide: Boolean get() = resources.configuration.screenWidthDp >= 600
    private val night: Boolean
        get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES || Themes.alwaysDark
    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val hosted: Boolean get() = vault.url?.contains("/o/") == true
    /** "your server" or "your account", for sentences. */
    private val where: String get() = if (hosted) "your account" else "your server"

    private fun go(to: Screen) {
        if (to != screen) notice = null
        screen = to
        render()
    }

    /** Rebuilds the current screen from the state above. */
    private fun render() {
        if (!::root.isInitialized) return
        Themes.load(prefs, LocalDate.now(zone))
        ui = Ui(this)
        holdTitleView = null
        holdHintView = null
        holdRing = null
        tagListHolder = null
        root.removeAllViews()
        root.setBackgroundColor(ui.color(R.color.bg))
        val shownScreen = if (screen == Screen.HOLD) holdUnder else screen
        root.addView(page(shownScreen), FrameLayout.LayoutParams(MATCH, MATCH))
        if (screen == Screen.HOLD) showHoldSheet() else closeHoldSheet()
        val lightBars = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        window.insetsController?.setSystemBarsAppearance(if (night) 0 else lightBars, lightBars)
    }

    private fun page(s: Screen): View = when (s) {
        Screen.WELCOME -> welcome()
        Screen.PAIRING -> pairing()
        Screen.HOME -> home()
        Screen.TAGS -> tags()
        Screen.TAPS -> taps()
        Screen.SERVER -> server()
        Screen.RESULT -> result()
        Screen.TAG -> tagDetail()
        Screen.NOTES -> notifications()
        Screen.SETTINGS -> settings()
        Screen.WALK -> walk()
        Screen.HOLD -> home()
    }

    /**
     * The 56dp top app bar: the Knura mark or a back (or close) button, the title, and [actions].
     * Built on MaterialToolbar so it reads as an app bar to TalkBack.
     */
    private fun appBar(title: String, back: (() -> Unit)? = null, close: Boolean = false, actions: List<View> = emptyList(),
                       titleSp: Float = 20f, titleColor: Int = ui.color(R.color.fg)): View {
        val bar = MaterialToolbar(this)
        bar.setBackgroundColor(ui.color(R.color.bg))
        bar.setContentInsetsRelative(0, 0)
        bar.setPadding(0, topInset, 0, 0)
        val row = ui.horizontal(4)
        row.setPadding(if (back == null) ui.dp(16) else ui.dp(4), 0, ui.dp(8), 0)
        if (back == null) {
            row.addView(LogoMark(this, ui.color(R.color.accent), ui.color(R.color.fg)), ui.lp(ui.dp(24), ui.dp(24), end = 8))
        } else {
            row.addView(ui.iconButton(if (close) R.drawable.ic_k_x else R.drawable.ic_k_back, if (close) getString(R.string.close) else "Back",
                ui.color(R.color.fg)) { back() })
        }
        val words = ui.singleLine(ui.text(title, titleSp, titleColor, if (titleSp >= 17f) 600 else 500)).apply {
            isAccessibilityHeading = true
        }
        row.addView(words, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = ui.dp(4) })
        for (a in actions) row.addView(a)
        bar.addView(row, Toolbar.LayoutParams(MATCH, ui.dp(56)))
        bar.layoutParams = LinearLayout.LayoutParams(MATCH, ui.dp(56) + topInset)
        return bar
    }

    /** The bell and the avatar (or settings) on the tabs' app bars. */
    private fun topActions(): List<View> {
        val unread = notes.count { it.unread }
        val bell = ui.iconButton(R.drawable.ic_k_bell, if (unread > 0) "Notifications, $unread new" else "Notifications") { openNotes() }
        if (unread > 0) {
            bell.addView(View(this).apply { background = ui.oval(ui.color(R.color.accent), ui.color(R.color.bg)) },
                FrameLayout.LayoutParams(ui.dp(9), ui.dp(9), Gravity.TOP or Gravity.END).apply { topMargin = ui.dp(8); rightMargin = ui.dp(9) })
        }
        val name = prefs.getString("name", null)
        val me: View = if (name.isNullOrBlank()) {
            ui.iconButton(R.drawable.ic_k_gear, "Settings") { openSettings() }
        } else {
            FrameLayout(this).apply {
                addView(ui.text(name.take(1).uppercase(), 13f, ui.color(R.color.fg), 600).apply {
                    gravity = Gravity.CENTER
                    background = ui.oval(ui.color(R.color.line_strong))
                }, FrameLayout.LayoutParams(ui.dp(32), ui.dp(32), Gravity.CENTER))
                contentDescription = "Settings"
                background = ui.ripple(20f)
                isClickable = true
                isFocusable = true
                setOnClickListener { openSettings() }
                layoutParams = LinearLayout.LayoutParams(ui.dp(40), ui.dp(40))
            }
        }
        return listOf(bell, me)
    }

    /** A scrolling column, narrow and centered on a wide screen. */
    private fun scroller(fill: (LinearLayout) -> Unit, bottomDp: Int, sideDp: Int = 16, topDp: Int = 4): ScrollView {
        val scroll = ScrollView(this).apply {
            clipToPadding = false
            isVerticalScrollBarEnabled = false
        }
        val column = ui.vertical()
        column.setPadding(ui.dp(sideDp), ui.dp(topDp), ui.dp(sideDp), ui.dp(bottomDp))
        fill(column)
        val holder = FrameLayout(this)
        holder.addView(column, FrameLayout.LayoutParams(if (wide) ui.dp(640) else MATCH, WRAP, Gravity.CENTER_HORIZONTAL))
        scroll.addView(holder, FrameLayout.LayoutParams(MATCH, WRAP))
        return scroll
    }

    /**
     * A tab: app bar, an optional fixed [header] (search or chips), the scrolling column, the
     * Check a tap button and the bottom navigation bar.
     */
    private fun tabPage(title: String, actions: List<View> = topActions(), header: View? = null, fill: (LinearLayout) -> Unit): View {
        val page = ui.vertical()
        page.addView(appBar(title, actions = actions))
        if (header != null) page.addView(header, ui.lp())
        val body = FrameLayout(this)
        body.addView(scroller(fill, bottomDp = 104, topDp = if (header == null) 4 else 0), FrameLayout.LayoutParams(MATCH, MATCH))
        body.addView(checkButton(), FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM or Gravity.END).apply {
            rightMargin = ui.dp(16)
            bottomMargin = ui.dp(16)
        })
        page.addView(body, LinearLayout.LayoutParams(MATCH, 0, 1f))
        page.addView(navBar())
        return page
    }

    /** A page off a tab, with a back (or close) button: a tag, notifications, settings, a result. */
    private fun subPage(title: String, back: () -> Unit, close: Boolean = false, actions: List<View> = emptyList(),
                        titleSp: Float = 18f, titleColor: Int = ui.color(R.color.fg), fill: (LinearLayout) -> Unit): View {
        val page = ui.vertical()
        page.addView(appBar(title, back, close, actions, titleSp, titleColor))
        page.addView(scroller(fill, bottomDp = 24 + (bottomInset / resources.displayMetrics.density).toInt()),
            LinearLayout.LayoutParams(MATCH, 0, 1f))
        return page
    }

    /**
     * A full-height step of a flow (welcome, pairing, walkthrough, a result): the column fills the
     * screen, so a [Ui.space] with a weight pushes the buttons to the bottom.
     */
    private fun flowPage(bar: View?, fill: (LinearLayout) -> Unit): View {
        val page = ui.vertical()
        if (bar != null) page.addView(bar) else page.addView(ui.space(), LinearLayout.LayoutParams(1, topInset))
        val scroll = ScrollView(this).apply { isFillViewport = true; isVerticalScrollBarEnabled = false }
        val column = ui.vertical()
        column.setPadding(ui.dp(24), ui.dp(8), ui.dp(24), bottomInset + ui.dp(24))
        fill(column)
        val holder = FrameLayout(this)
        holder.addView(column, FrameLayout.LayoutParams(if (wide) ui.dp(560) else MATCH, MATCH, Gravity.CENTER_HORIZONTAL))
        scroll.addView(holder, FrameLayout.LayoutParams(MATCH, MATCH))
        page.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))
        return page
    }

    private fun checkButton(): View = ExtendedFloatingActionButton(this).apply {
        text = getString(R.string.check_a_tap)
        isAllCaps = false
        typeface = ui.font(600)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        icon = getDrawable(R.drawable.ic_k_nfc)
        iconSize = ui.dp(22)
        iconTint = ui.csl(ui.color(R.color.on_accent))
        setTextColor(ui.color(R.color.on_accent))
        backgroundTintList = ui.csl(ui.color(R.color.accent))
        rippleColor = ui.csl(Themes.withAlpha(ui.color(R.color.on_accent), 0x29))
        shapeAppearanceModel = ShapeAppearanceModel.builder().setAllCornerSizes(ui.dp(16).toFloat()).build()
        setOnClickListener { start(Action.TAP) }
    }

    private fun navBar(): View {
        val nav = BottomNavigationView(this)
        val items = listOf(
            Triple(Screen.HOME, R.drawable.ic_k_home, "Home"),
            Triple(Screen.TAGS, R.drawable.ic_k_tag, "Tags"),
            Triple(Screen.TAPS, R.drawable.ic_k_activity, "Taps"),
            Triple(Screen.SERVER, if (hosted) R.drawable.ic_k_cloud else R.drawable.ic_k_server, if (hosted) "Account" else "Server"),
        )
        items.forEachIndexed { i, (_, icon, label) -> nav.menu.add(Menu.NONE, i + 1, i, label).setIcon(icon) }
        nav.labelVisibilityMode = NavigationBarView.LABEL_VISIBILITY_LABELED
        nav.setBackgroundColor(ui.color(R.color.nav_bg))
        nav.elevation = 0f
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        val tint = ColorStateList(states, intArrayOf(ui.color(R.color.fg), ui.color(R.color.muted)))
        nav.itemIconTintList = tint
        nav.itemTextColor = tint
        nav.itemActiveIndicatorColor = ui.csl(ui.color(R.color.s3))
        nav.itemRippleColor = ui.csl(ui.color(R.color.ripple))
        nav.setItemTextAppearanceActive(R.style.TextAppearance_Knura_Label)
        nav.setItemTextAppearanceInactive(R.style.TextAppearance_Knura_Label)
        val current = items.indexOfFirst { it.first == screen }
        if (current >= 0) nav.selectedItemId = current + 1
        nav.setOnItemSelectedListener { item ->
            go(items[item.itemId - 1].first)
            true
        }
        nav.setOnItemReselectedListener { }
        // The app sets the bottom inset itself, so the bar lines up with the rest of the page.
        ViewCompat.setOnApplyWindowInsetsListener(nav, null)
        nav.setPadding(0, 0, 0, bottomInset)
        val box = ui.vertical()
        box.addView(ui.line(), ui.lp(height = 1))
        box.addView(nav, ui.lp())
        return box
    }

    /** A short message at the top of a page: what just happened, or what went wrong. */
    private fun noticeLine(col: LinearLayout) {
        val text = notice ?: if (nfc == null) "This phone has no NFC, so it can't talk to tags." else null
        if (text.isNullOrEmpty()) return
        val bad = noticeBad || nfc == null
        val card = if (bad) ui.alertCard(ui.color(R.color.bad), null) else ui.card()
        val row = ui.horizontal(12).apply { setPadding(ui.dp(16), ui.dp(12), ui.dp(12), ui.dp(12)) }
        if (bad) row.addView(ui.dot(ui.color(R.color.bad)))
        row.addView(ui.text(text, 14f, ui.color(R.color.fg)).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }, LinearLayout.LayoutParams(0, WRAP, 1f))
        row.addView(ui.iconButton(R.drawable.ic_k_x, "Dismiss", ui.color(R.color.muted)) {
            notice = null
            render()
        })
        ui.inside(card).addView(row)
        col.addView(card, ui.lp(top = 8, bottom = 4))
    }

    // ---------------------------------------------------------------- welcome and pairing

    private fun welcome(): View = flowPage(null) { col ->
        val top = ui.horizontal(10)
        top.addView(LogoMark(this, ui.color(R.color.accent), ui.color(R.color.fg)), LinearLayout.LayoutParams(ui.dp(28), ui.dp(28)))
        top.addView(ui.text("Knura", 17f, ui.color(R.color.fg), 600), LinearLayout.LayoutParams(0, WRAP, 1f))
        top.addView(ui.pill("Not paired"))
        col.addView(top, ui.lp(height = ui.dp(48)))
        col.addView(LogoMark(this, ui.color(R.color.accent), ui.color(R.color.fg)),
            ui.lp(ui.dp(120), ui.dp(120), top = 24, bottom = 8, gravity = Gravity.CENTER_HORIZONTAL))
        col.addView(ui.text("Pair this phone", 26f, ui.color(R.color.fg), 600).apply { isAccessibilityHeading = true }, ui.lp(top = 16))
        col.addView(ui.text("With your own Knura server, or a hosted account. Your keys stay there. The phone only passes messages to the tag.",
            15f, ui.color(R.color.soft)), ui.lp(top = 10))

        val first = ui.horizontal(12).apply { gravity = Gravity.TOP; setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14)) }
        first.addView(stepNumber(1, Step.PENDING))
        val firstText = ui.vertical(8)
        firstText.addView(ui.text("On your Knura dashboard, open Phones and choose Pair a phone. Or, in a terminal on that computer, run:",
            14f, ui.color(R.color.fg)))
        firstText.addView(codeBox("knurctl admin pair-phone <name>"))
        first.addView(firstText, LinearLayout.LayoutParams(0, WRAP, 1f))
        val second = ui.horizontal(12).apply { gravity = Gravity.TOP; setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14)) }
        second.addView(stepNumber(2, Step.PENDING))
        second.addView(ui.text("Scan the code it shows. For your own server, be on the same Wi-Fi. A hosted account shows its code under Phones too.",
            14f, ui.color(R.color.fg)), LinearLayout.LayoutParams(0, WRAP, 1f))
        col.addView(ui.card(listOf(first, second)), ui.lp(top = 20))
        noticeLine(col)
        col.addView(ui.space(16, 1f), LinearLayout.LayoutParams(1, 0, 1f).apply { height = ui.dp(16) })
        col.addView(ui.button("Scan pairing code", icon = R.drawable.ic_k_qr, full = true) { scanPairingCode() }, ui.lp(top = 16))
    }

    private fun pairing(): View = flowPage(null) { col ->
        col.addView(ui.space(weight = 1f), LinearLayout.LayoutParams(1, 0, 1f))
        col.addView(LogoMark(this, ui.color(R.color.accent), ui.color(R.color.fg)),
            ui.lp(ui.dp(96), ui.dp(96), top = 24, bottom = 8, gravity = Gravity.CENTER_HORIZONTAL))
        col.addView(ui.text(if (pairHosted) "Connecting to your account" else "Connecting to your server", 26f, ui.color(R.color.fg), 600).apply {
            gravity = Gravity.CENTER
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }, ui.lp(top = 16))
        col.addView(ui.singleLine(ui.text(pairUrl.removePrefix("https://"), 13f, ui.color(R.color.accent_text), mono = true), middle = true).apply {
            gravity = Gravity.CENTER
        }, ui.lp(top = 8))
        col.addView(ui.space(weight = 1f), LinearLayout.LayoutParams(1, 0, 1f))
        val names = listOf("Code scanned", if (pairHosted) "Account answered" else "Server certificate pinned", "Token locked to your fingerprint")
        val rows = names.mapIndexed { i, name ->
            val state = when {
                i < pairStep -> Step.DONE
                i == pairStep -> Step.ACTIVE
                else -> Step.PENDING
            }
            ui.horizontal(12).apply {
                setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14))
                addView(stepNumber(i + 1, state))
                addView(ui.text(name, 14f, ui.color(if (state == Step.PENDING) R.color.muted else R.color.fg), if (state == Step.ACTIVE) 500 else 400),
                    LinearLayout.LayoutParams(0, WRAP, 1f))
                addView(ui.text(when (state) { Step.DONE -> "Done"; Step.ACTIVE -> "Now"; Step.PENDING -> "" }, 12f, ui.color(R.color.muted)))
            }
        }
        col.addView(ui.card(rows), ui.lp(top = 16))
        noticeLine(col)
        col.addView(ui.button(getString(R.string.cancel), Ui.Kind.OUTLINED, full = true) { showHome(null) }, ui.lp(top = 16))
    }

    /** A numbered circle for a list of steps: grey, orange while it is happening, green with a tick when done. */
    private fun stepNumber(n: Int, state: Step): View {
        val (fill, fg) = when (state) {
            Step.DONE -> ui.color(R.color.ok) to ui.color(R.color.bg)
            Step.ACTIVE -> ui.color(R.color.accent) to ui.color(R.color.on_accent)
            Step.PENDING -> ui.color(R.color.s3) to ui.color(R.color.soft)
        }
        val box = FrameLayout(this).apply { background = ui.oval(fill) }
        if (state == Step.DONE) {
            box.addView(ui.icon(R.drawable.ic_k_check, 14, fg), FrameLayout.LayoutParams(ui.dp(14), ui.dp(14), Gravity.CENTER))
        } else {
            box.addView(ui.text(n.toString(), 12f, fg, 600).apply { gravity = Gravity.CENTER }, FrameLayout.LayoutParams(MATCH, MATCH))
        }
        box.layoutParams = LinearLayout.LayoutParams(ui.dp(24), ui.dp(24))
        return box
    }

    /** A command or log in JetBrains Mono on the page color. */
    private fun codeBox(text: String): TextView = ui.text(text, 12f, ui.color(R.color.soft), mono = true).apply {
        background = ui.rounded(ui.color(R.color.bg), 8f, ui.color(R.color.line))
        setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8))
        setTextIsSelectable(true)
    }

    // ---------------------------------------------------------------- home

    private fun home(): View = tabPage("Home") { col ->
        val holiday = Themes.active.holiday
        val season = Themes.season(ui.night)
        if (holiday != null && season != null) {
            val strip = StripView(this, holiday, season, ui.color(R.color.fg))
            col.addView(strip, ui.lp(height = ui.dp(strip.heightDp), bottom = 8))
        }
        col.addView(statusCard())
        noticeLine(col)
        if (link == Link.OFFLINE) {
            offline(col)
            return@tabPage
        }
        val s = snapshot
        val weekAgo = Instant.now().minus(Duration.ofDays(7))
        val stop = s?.taps?.firstOrNull { !it.ok && it.time.isAfter(weekAgo) }
        if (stop != null) {
            val name = stop.uid?.let { tagTitle(it) } ?: "a tag"
            val card = ui.alertCard(ui.color(R.color.bad)) { tapSheet(stop) }
            ui.inside(card).addView(ui.row(null, "${stoppedTitle(stop)} on $name", "${Words.short(stop.time, zone)} · nothing ran",
                end = ui.icon(R.drawable.ic_k_chev, 18, ui.color(R.color.muted))).apply {
                addView(ui.dot(ui.color(R.color.bad)), 0)
            })
            col.addView(card, ui.lp(top = 12))
        }
        if (s?.tags?.isEmpty() == true) col.addView(firstTagCard(), ui.lp(top = 12))
        if (s != null && s.taps.isNotEmpty()) {
            col.addView(ui.section("Recent taps", "See all") { go(Screen.TAPS) }, ui.lp(top = 12))
            col.addView(ui.card(s.taps.take(4).map { tapRow(it) }))
        }
        col.addView(ui.section("Tag tools"), ui.lp(top = 12))
        col.addView(ui.card(listOf(
            ui.row(R.drawable.ic_k_key, "Set up a tag", "Give a blank tag its own keys") { start(Action.PROVISION) },
            ui.row(R.drawable.ic_k_card, "Claim a tag", "It came with a claim card") { start(Action.CLAIM) },
            ui.row(R.drawable.ic_k_info, "Tag info", "UID, keys and link") { start(Action.INFO) },
            ui.row(R.drawable.ic_k_reset, "Reset a tag", "Back to factory keys") { confirmReset() },
        )))
    }

    /** Home's top card: online or not, today's and this week's taps, and the last seven days. */
    private fun statusCard(): View {
        val s = snapshot
        val card = ui.card { refresh() }
        val box = ui.vertical().apply { setPadding(ui.dp(16), ui.dp(16), ui.dp(16), ui.dp(14)) }
        val top = ui.horizontal(8)
        val (dot, words) = when (link) {
            Link.ONLINE -> ui.color(R.color.ok) to (if (hosted) "Your account is online" else "Your server is online")
            Link.OFFLINE -> ui.color(R.color.bad) to (if (hosted) "Can't reach your account" else "Can't reach your server")
            Link.UNKNOWN -> ui.color(R.color.muted) to (if (hosted) "Hosted account" else "Your server")
        }
        top.addView(ui.dot(dot))
        top.addView(ui.singleLine(ui.text(words, 13f, ui.color(R.color.soft))))
        top.addView(ui.singleLine(ui.text(address(), 12f, ui.color(R.color.muted), mono = true), middle = true).apply {
            gravity = Gravity.END
        }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = ui.dp(8) })
        box.addView(top)
        if (s != null && link != Link.OFFLINE) {
            val big = ui.horizontal(20).apply { gravity = Gravity.BOTTOM }
            big.addView(bigNumber(s.tapsToday(zone).toString(), "taps today", ui.color(R.color.fg)))
            big.addView(bigNumber(s.lastSevenDays(zone).sum().toString(), "this week", ui.color(R.color.soft)))
            big.addView(ui.space(), LinearLayout.LayoutParams(0, 1, 1f))
            big.addView(BarsView(this, ui.color(R.color.bar), ui.color(R.color.muted)).apply { setValues(s.lastSevenDays(zone), LocalDate.now(zone)) },
                LinearLayout.LayoutParams(ui.dp(96), ui.dp(36)))
            box.addView(big, ui.lp(top = 12))
        }
        val updated = when {
            loading -> "Checking…"
            s != null -> "Updated ${Words.ago(s.at, zone).replaceFirstChar { it.lowercase() }} · tap to refresh"
            else -> "Tap to unlock and load your taps"
        }
        box.addView(ui.text(updated, 12f, ui.color(R.color.muted)), ui.lp(top = 10))
        ui.inside(card).addView(box)
        card.contentDescription = "$words. $updated"
        return card
    }

    private fun bigNumber(value: String, label: String, color: Int): View = ui.vertical().apply {
        addView(ui.text(value, 32f, color, 600))
        addView(ui.text(label, 13f, ui.color(R.color.muted)))
    }

    /** The server's address without https://. */
    private fun address(): String = vault.url?.removePrefix("https://")?.removeSuffix("/") ?: ""

    private fun offline(col: LinearLayout) {
        val card = ui.card()
        val box = ui.vertical().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(ui.dp(20), ui.dp(28), ui.dp(20), ui.dp(20))
        }
        box.addView(ui.iconBox(R.drawable.ic_k_warn, 56, 26, ui.color(R.color.bad), ui.color(R.color.s3), 16f))
        box.addView(ui.text(if (hosted) "Can't reach your account" else "Can't reach your server", 17f, ui.color(R.color.fg), 600)
            .apply { gravity = Gravity.CENTER }, ui.lp(top = 14))
        box.addView(ui.text(linkError ?: "It didn't answer. Check that knurd is running and this phone is on the same network.",
            14f, ui.color(R.color.muted)).apply { gravity = Gravity.CENTER }, ui.lp(top = 6))
        snapshot?.let { s ->
            box.addView(ui.text("Last seen ${Words.ago(s.at, zone).replaceFirstChar { it.lowercase() }}", 12f, ui.color(R.color.muted))
                .apply { gravity = Gravity.CENTER }, ui.lp(top = 8))
        }
        val buttons = ui.horizontal(8)
        buttons.addView(ui.button("How to fix", Ui.Kind.OUTLINED) { open("https://docs.knura.io") }, LinearLayout.LayoutParams(0, WRAP, 1f))
        buttons.addView(ui.button(getString(R.string.try_again), Ui.Kind.TONAL) { refresh() }, LinearLayout.LayoutParams(0, WRAP, 1f))
        box.addView(buttons, ui.lp(top = 18))
        ui.inside(card).addView(box)
        col.addView(card, ui.lp(top = 12))
    }

    /** Home's prompt to set up a first tag, while the server has none. */
    private fun firstTagCard(): View = ui.card(listOf(
        ui.row(R.drawable.ic_k_walk, "Set up your first tag", "Five quick steps, start to first tap", iconTint = ui.color(R.color.accent_text)) {
            startWalk()
        },
    ))

    /** One tap in a list: the tag's icon and name, the result with its dot, and when. */
    private fun tapRow(tap: Snapshot.Tap): View {
        val uid = tap.uid
        val tone = ui.color(if (tap.ok) R.color.ok else R.color.bad)
        return ui.row(tagIcon(uid), if (uid == null) "Unknown tag" else tagTitle(uid),
            subView = ui.statusLine(Words.result(tap.status), tone, colorWord = !tap.ok),
            end = ui.text(Words.short(tap.time, zone), 12f, ui.color(R.color.muted))) { tapSheet(tap) }
    }

    /** "Copied link stopped" or "Not genuine tap stopped", for a stopped tap's heading. */
    private fun stoppedTitle(tap: Snapshot.Tap) = when (tap.status) {
        "replay" -> "Copied link stopped"
        "refused" -> "Tap from another phone stopped"
        else -> "Not genuine tap stopped"
    }

    /** A tap's details in a bottom sheet, with a way on to its tag. */
    private fun tapSheet(tap: Snapshot.Tap) {
        val sheet = BottomSheetDialog(this)
        val col = ui.vertical().apply { setPadding(0, ui.dp(4), 0, ui.dp(24) + bottomInset) }
        val uid = tap.uid
        val tone = ui.color(if (tap.ok) R.color.ok else R.color.bad)
        val head = ui.horizontal(14).apply { setPadding(ui.dp(24), 0, ui.dp(24), 0) }
        head.addView(ui.iconBox(tagIcon(uid), 48, 24, ui.color(R.color.soft), ui.color(R.color.s3), 12f))
        val words = ui.vertical(2)
        words.addView(ui.singleLine(ui.text(if (uid == null) "Unknown tag" else tagTitle(uid), 20f, ui.color(R.color.fg), 600)))
        words.addView(ui.statusLine(Words.result(tap.status), tone, colorWord = !tap.ok))
        head.addView(words, LinearLayout.LayoutParams(0, WRAP, 1f))
        col.addView(head)
        val rows = mutableListOf<View>(
            ui.keyValue("When", WHEN.format(tap.time.atZone(zone))),
        )
        if (tap.counter != null) rows += ui.keyValue("Tap number", "#${tap.counter}", mono = true)
        if (uid != null) rows += ui.keyValue("Tag UID", uid, mono = true)
        rows += ui.keyValue("Ran", when {
            !tap.ok -> "Nothing. It was stopped"
            tap.actions == 0 -> "No actions"
            tap.actions == 1 -> "1 action"
            else -> "${tap.actions} actions"
        })
        col.addView(ui.card(rows).apply { strokeWidth = ui.dp(1) }, ui.lp(top = 16, start = 16, end = 16))
        if (!tap.ok) {
            col.addView(ui.text(Words.tapDetail(tap) + ". Knura stopped it, so nothing ran.", 13f, ui.color(R.color.soft)),
                ui.lp(top = 12, start = 24, end = 24))
        }
        if (uid != null && snapshot?.tags?.any { it.uid == uid } == true) {
            col.addView(ui.button("Open ${tagTitle(uid)}", Ui.Kind.OUTLINED) {
                sheet.dismiss()
                showTag(uid)
            }, ui.lp(WRAP, WRAP, top = 16, end = 24, gravity = Gravity.END))
        }
        showSheet(sheet, col)
    }

    /** Puts [content] in [sheet] with the app's card color and shows it fully open. */
    private fun showSheet(sheet: BottomSheetDialog, content: View) {
        sheet.setContentView(content)
        sheet.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.backgroundTintList = ui.csl(ui.color(R.color.card))
        sheet.behavior.skipCollapsed = true
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        if (!sheet.isShowing) sheet.show()
    }

    // ---------------------------------------------------------------- tabs

    private fun tags(): View {
        val s = snapshot
        val add = ui.iconButton(R.drawable.ic_k_plus, "Set up a tag") { start(Action.PROVISION) }
        val search = if (s != null && s.tags.size > 3) searchField(s.tags.size) else null
        return tabPage("Tags", listOf(add) + topActions(), header = search) { col ->
            noticeLine(col)
            when {
                s == null -> locked(col, "Unlock to see your tags")
                s.tags.isEmpty() -> emptyTags(col)
                else -> {
                    val holder = ui.vertical()
                    tagListHolder = holder
                    fillTagList(holder)
                    col.addView(holder)
                    val shared = s.tags.any { it.shared }
                    col.addView(ui.text(if (shared) "Names match $where's dashboard." else "Names stay on this phone.", 12f, ui.color(R.color.muted)),
                        ui.lp(top = 12, start = 4))
                    updatedLine(col, s)
                }
            }
        }
    }

    /** The search field over the tag list; typing filters the list without redrawing the page. */
    private fun searchField(count: Int): View {
        val box = ui.horizontal(10).apply {
            background = ui.rounded(ui.color(R.color.s2), 24f)
            setPadding(ui.dp(16), 0, ui.dp(8), 0)
        }
        box.addView(ui.icon(R.drawable.ic_k_search, 18, ui.color(R.color.muted)))
        val input = EditText(this).apply {
            hint = "Search $count tags"
            setText(tagQuery)
            setSelection(tagQuery.length)
            background = null
            typeface = ui.font(400)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(ui.color(R.color.fg))
            setHintTextColor(ui.color(R.color.muted))
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            contentDescription = "Search tags"
            setPadding(0, 0, 0, 0)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(e: Editable?) {
                    tagQuery = e?.toString() ?: ""
                    tagListHolder?.let { fillTagList(it) }
                }
            })
        }
        box.addView(input, LinearLayout.LayoutParams(0, ui.dp(48), 1f))
        val wrap = FrameLayout(this).apply { setPadding(ui.dp(16), ui.dp(4), ui.dp(16), ui.dp(8)) }
        wrap.addView(box, FrameLayout.LayoutParams(if (wide) ui.dp(608) else MATCH, ui.dp(48), Gravity.CENTER_HORIZONTAL))
        return wrap
    }

    private fun fillTagList(holder: LinearLayout) {
        holder.removeAllViews()
        val s = snapshot ?: return
        val q = tagQuery.trim().lowercase()
        val list = sortedTags(s).filter { q.isEmpty() || tagTitle(it.uid).lowercase().contains(q) || it.uid.lowercase().contains(q) }
        if (list.isEmpty()) {
            holder.addView(emptyNote("No tags match", "Try another name."))
            return
        }
        val weekAgo = Instant.now().minus(Duration.ofDays(7))
        holder.addView(ui.card(list.map { t ->
            val mine = s.taps.filter { it.uid == t.uid }
            val week = mine.count { it.ok && it.time.isAfter(weekAgo) }
            val stopped = mine.any { !it.ok && it.time.isAfter(weekAgo) }
            val last = mine.maxByOrNull { it.time }
            val sub: View = if (stopped) {
                ui.statusLine("Stopped tap this week", ui.color(R.color.bad), colorWord = true)
            } else {
                ui.singleLine(ui.text(if (last == null) "No taps yet"
                    else "Last tap ${Words.ago(last.time, zone).replaceFirstChar { it.lowercase() }} · $week this week", 13f, ui.color(R.color.muted)))
            }
            ui.row(TagIcons.of(t.icon), tagTitle(t.uid), subView = sub) { showTag(t.uid) }
        }))
    }

    private fun taps(): View {
        val s = snapshot
        val chips = if (s == null) null else HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            val row = ui.horizontal(8).apply { setPadding(ui.dp(16), 0, ui.dp(16), ui.dp(4)) }
            listOf("All", "Genuine", "Stopped").forEachIndexed { i, word ->
                row.addView(ui.chip(word, i == tapFilter) { tapFilter = i; render() })
            }
            addView(row)
        }
        return tabPage("Taps", header = chips) { col ->
            noticeLine(col)
            if (s == null) {
                locked(col, "Unlock to see your taps")
                return@tabPage
            }
            val shownTaps = s.taps.filter { tapFilter == 0 || (tapFilter == 1) == it.ok }
            if (shownTaps.isEmpty()) {
                col.addView(emptyNote(if (s.taps.isEmpty()) "No taps yet" else "No taps like that",
                    if (s.taps.isEmpty()) "Taps show up here once ${where} has checked one." else "Try All."))
            } else {
                val today = LocalDate.now(zone)
                val groups = shownTaps.groupBy {
                    val day = it.time.atZone(zone).toLocalDate()
                    when {
                        day == today -> "Today"
                        day == today.minusDays(1) -> "Yesterday"
                        day.isAfter(today.minusDays(7)) -> "This week"
                        else -> "Earlier"
                    }
                }
                for (name in listOf("Today", "Yesterday", "This week", "Earlier")) {
                    val list = groups[name] ?: continue
                    col.addView(ui.group(name), ui.lp(top = 12, bottom = 8, start = 4))
                    col.addView(ui.card(list.map { tapRow(it) }))
                }
            }
            updatedLine(col, s)
        }
    }

    private fun server(): View = tabPage(if (hosted) "Account" else "Server") { col ->
        noticeLine(col)
        val s = snapshot
        if (s == null) {
            locked(col, "Unlock to see $where")
            return@tabPage
        }
        val st = s.status
        val card = ui.card { refresh() }
        val box = ui.vertical().apply { setPadding(ui.dp(16), ui.dp(16), ui.dp(16), ui.dp(16)) }
        val top = ui.horizontal(8)
        val (dot, word) = when (link) {
            Link.ONLINE -> ui.color(R.color.ok) to "Online"
            Link.OFFLINE -> ui.color(R.color.bad) to "Offline"
            Link.UNKNOWN -> ui.color(R.color.muted) to "Not checked yet"
        }
        top.addView(ui.dot(dot))
        top.addView(ui.text(word, 13f, ui.color(R.color.soft)), LinearLayout.LayoutParams(0, WRAP, 1f))
        top.addView(ui.text(if (loading) "Checking…" else "Updated ${Words.ago(s.at, zone).replaceFirstChar { it.lowercase() }}", 12f,
            ui.color(R.color.muted)))
        box.addView(top)
        val who = ui.horizontal(14)
        if (hosted) {
            who.addView(FrameLayout(this).apply {
                background = ui.rounded(ui.color(R.color.s3), 12f)
                addView(LogoMark(this@MainActivity, ui.color(R.color.accent), ui.color(R.color.fg)),
                    FrameLayout.LayoutParams(ui.dp(26), ui.dp(26), Gravity.CENTER))
            }, LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)))
        } else {
            who.addView(ui.iconBox(R.drawable.ic_k_server, 48, 24, ui.color(R.color.soft), ui.color(R.color.s3), 12f))
        }
        val words = ui.vertical(2)
        words.addView(ui.singleLine(ui.text(if (hosted) "Hosted account" else "Your server", 17f, ui.color(R.color.fg), 600)))
        val tagWord = if (s.tags.size == 1) "1 tag" else "${s.tags.size} tags"
        words.addView(ui.singleLine(ui.text(if (st != null && !hosted) "Up ${Words.uptime(st.uptimeSeconds)} · $tagWord" else tagWord,
            13f, ui.color(R.color.muted))))
        who.addView(words, LinearLayout.LayoutParams(0, WRAP, 1f))
        box.addView(who, ui.lp(top = 14))
        ui.inside(card).addView(box)
        col.addView(card)

        val backup = st?.backup
        val backupDay = backup?.latestDay()?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val backupAge = backupDay?.let { Duration.between(it.atStartOfDay(), LocalDate.now(zone).atStartOfDay()).toDays() }
        if (st != null && !hosted && backup != null && (backupAge == null || backupAge > 30)) {
            val warn = ui.alertCard(ui.color(R.color.warn)) { backupTip() }
            ui.inside(warn).addView(ui.row(null, if (backupAge == null) "No key backup yet" else "Backup is $backupAge days old",
                "Make a fresh one on your server's dashboard", end = ui.icon(R.drawable.ic_k_chev, 18, ui.color(R.color.muted))).apply {
                addView(ui.dot(ui.color(R.color.warn)), 0)
            })
            col.addView(warn, ui.lp(top = 12))
        }

        col.addView(ui.section("Connection"), ui.lp(top = 12))
        val rows = mutableListOf<View>(ui.keyValue("Address", address(), mono = true))
        rows += ui.keyValue("Certificate", if (hosted) "Public certificate" else "Pinned", lead = if (hosted) null else ui.dot(ui.color(R.color.ok)))
        if (st != null) {
            rows += ui.keyValue("Tap link", st.publicUrl?.removePrefix("https://") ?: "Not set", mono = st.publicUrl != null)
            if (!hosted) rows += ui.keyValue("Keys", if (st.keys == "master") "Per tag, from one master key" else "Fixed keys")
            if (!hosted) rows += ui.keyValue("Resolver", st.resolverOwner?.let { "Owner $it" } ?: "Not registered")
        }
        if (backup != null && !hosted) {
            rows += ui.keyValue("Key backup", if (backupAge == null) "Not made yet" else if (backupAge == 0L) "Today" else "$backupAge days old",
                lead = ui.dot(ui.color(if (backupAge != null && backupAge <= 30) R.color.ok else R.color.warn)))
        }
        rows += ui.keyValue("This phone signs its taps", if (tapRoute() != null) "Yes" else "Not yet")
        rows += ui.keyValue("Unlock", "Fingerprint or screen lock")
        col.addView(ui.card(rows))

        val tokens = s.tokens
        if (tokens != null && tokens.isNotEmpty()) {
            col.addView(ui.section("Phones and tokens", note = "${tokens.size} in use"), ui.lp(top = 12))
            col.addView(ui.card(tokens.map { name ->
                val you = name == s.you
                ui.row(R.drawable.ic_k_phone, name, if (you) "This phone" else "Paired phone or knurctl", titleMono = true,
                    end = if (you) ui.pill("This phone", ui.color(R.color.accent_text))
                    else ui.button("Remove", Ui.Kind.OUTLINED, small = true) { confirmRemove(name, false) })
            }))
        }
        if (hosted) {
            col.addView(ui.card(listOf(ui.row(R.drawable.ic_k_ext, "Open the dashboard", "app.knura.io",
                end = ui.icon(R.drawable.ic_k_ext, 16, ui.color(R.color.muted))) { open("https://app.knura.io/app") })), ui.lp(top = 16))
        }
        col.addView(ui.button(if (hosted) "Forget this account on this phone" else "Forget this server on this phone", Ui.Kind.DANGER, full = true) {
            confirmForget()
        }, ui.lp(top = 16))
    }

    private fun backupTip() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Make a fresh backup")
            .setMessage("Backups are made on the computer that runs Knura. Open its dashboard, then Keys and backup. " +
                "Or run knurctl backup create there.")
            .setPositiveButton("Done", null)
            .show()
    }

    private fun emptyNote(title: String, body: String): View = ui.vertical().apply {
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(ui.dp(16), ui.dp(32), ui.dp(16), ui.dp(32))
        addView(ui.text(title, 15f, ui.color(R.color.fg), 600).apply { gravity = Gravity.CENTER })
        addView(ui.text(body, 14f, ui.color(R.color.muted)).apply { gravity = Gravity.CENTER }, ui.lp(top = 4))
    }

    private fun emptyTags(col: LinearLayout) {
        val card = ui.card()
        val box = ui.vertical().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(ui.dp(20), ui.dp(32), ui.dp(20), ui.dp(20))
        }
        box.addView(ui.iconBox(R.drawable.ic_k_tag, 56, 26, ui.color(R.color.soft), ui.color(R.color.s3), 16f))
        box.addView(ui.text("No tags yet", 17f, ui.color(R.color.fg), 600), ui.lp(WRAP, WRAP, top = 14))
        box.addView(ui.text("Set up a blank NTAG 424 DNA tag, or claim one that came with a claim card.", 14f, ui.color(R.color.muted))
            .apply { gravity = Gravity.CENTER }, ui.lp(top = 6))
        val buttons = ui.horizontal(8)
        buttons.addView(ui.button("Claim a tag", Ui.Kind.OUTLINED) { start(Action.CLAIM) }, LinearLayout.LayoutParams(0, WRAP, 1f))
        buttons.addView(ui.button("Set up a tag", Ui.Kind.TONAL) { start(Action.PROVISION) }, LinearLayout.LayoutParams(0, WRAP, 1f))
        box.addView(buttons, ui.lp(top = 18))
        box.addView(ui.button("Walk me through it", Ui.Kind.TEXT) { startWalk() }, ui.lp(WRAP, WRAP, top = 4))
        ui.inside(card).addView(box)
        col.addView(card, ui.lp(top = 4))
    }

    private fun locked(col: LinearLayout, why: String) {
        val card = ui.card()
        val box = ui.vertical().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(ui.dp(20), ui.dp(32), ui.dp(20), ui.dp(24))
        }
        box.addView(ui.iconBox(R.drawable.ic_k_lock, 56, 26, ui.color(R.color.soft), ui.color(R.color.s3), 16f))
        box.addView(ui.text(if (loading) "Loading…" else why, 17f, ui.color(R.color.fg), 600).apply { gravity = Gravity.CENTER }, ui.lp(top = 14))
        box.addView(ui.text("Your fingerprint or screen lock keeps the token on this phone safe.", 14f, ui.color(R.color.muted))
            .apply { gravity = Gravity.CENTER }, ui.lp(top = 4))
        if (!loading) box.addView(ui.button("Unlock", icon = R.drawable.ic_k_finger) { refresh() }, ui.lp(WRAP, WRAP, top = 16))
        ui.inside(card).addView(box)
        col.addView(card, ui.lp(top = 4))
    }

    private fun updatedLine(col: LinearLayout, s: Snapshot) {
        col.addView(ui.text("Updated ${Words.ago(s.at, zone).replaceFirstChar { it.lowercase() }}", 12f, ui.color(R.color.muted))
            .apply { gravity = Gravity.CENTER }, ui.lp(top = 16))
    }

    // ---------------------------------------------------------------- holding a tag, and the result

    /** The hold-a-tag sheet over the page the session started from, kept as it was across redraws. */
    private fun showHoldSheet() {
        val sheet = holdSheet ?: BottomSheetDialog(this).also { d ->
            d.setOnCancelListener { if (screen == Screen.HOLD) cancelHold() }
            holdSheet = d
        }
        showSheet(sheet, holdContent())
    }

    private fun closeHoldSheet() {
        holdSheet?.dismiss()
        holdSheet = null
    }

    private fun holdContent(): View {
        val a = running ?: action
        val col = ui.vertical().apply { setPadding(ui.dp(24), ui.dp(4), ui.dp(24), ui.dp(20) + bottomInset) }
        col.addView(ui.text(a.label, 20f, ui.color(R.color.fg), 600).apply { isAccessibilityHeading = true })
        col.addView(ui.text(when (a) {
            Action.PROVISION -> "Use a blank NTAG 424 DNA tag."
            Action.CLAIM -> "Hold the tag that came with this card."
            Action.RESET -> "Its keys go back to the factory ones."
            Action.INFO -> "Any NTAG 424 DNA tag."
            Action.TAP -> "Any tag set up with Knura."
        }, 14f, ui.color(R.color.soft)), ui.lp(top = 4))
        val ring = PulseRing(this, ui.color(R.color.accent), ui.color(R.color.s2), ui.color(R.color.line_strong)).apply { found = holdFound }
        holdRing = ring
        val art = FrameLayout(this)
        art.addView(ring, FrameLayout.LayoutParams(ui.dp(200), ui.dp(200), Gravity.CENTER))
        art.addView(ui.icon(if (holdFound) R.drawable.ic_k_nfc else R.drawable.ic_k_phone, 40, ui.color(R.color.accent)),
            FrameLayout.LayoutParams(ui.dp(40), ui.dp(40), Gravity.CENTER))
        col.addView(art, ui.lp(height = ui.dp(200), top = 16))
        val title = ui.text(holdTitle, 15f, ui.color(R.color.fg), 500).apply {
            gravity = Gravity.CENTER
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        holdTitleView = title
        col.addView(title, ui.lp(top = 16))
        val hint = ui.text(holdHint, 13f, ui.color(if (holdHintBad) R.color.bad else R.color.muted)).apply {
            gravity = Gravity.CENTER
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        holdHintView = hint
        col.addView(hint, ui.lp(top = 4))
        if (a == Action.PROVISION || a == Action.RESET) {
            val row = ui.horizontal(12).apply { setPadding(ui.dp(16), ui.dp(6), ui.dp(12), ui.dp(6)); minimumHeight = ui.dp(56) }
            row.addView(ui.text(getString(R.string.knura_keys), 14f, ui.color(R.color.fg)), LinearLayout.LayoutParams(0, WRAP, 1f))
            val sw = ui.switch(from == "knura", getString(R.string.knura_keys)) { on -> from = if (on) "knura" else "factory" }
            row.addView(sw)
            row.setOnClickListener { sw.toggle() }
            col.addView(ui.card(listOf(row)).apply { setCardBackgroundColor(ui.color(R.color.s2)) }, ui.lp(top = 16))
        }
        col.addView(ui.button(getString(R.string.cancel), Ui.Kind.TEXT) { cancelHold() }, ui.lp(WRAP, WRAP, top = 12, gravity = Gravity.CENTER_HORIZONTAL))
        return col
    }

    /** Shows the hold sheet's new words without rebuilding it. */
    private fun updateHold() {
        holdTitleView?.text = holdTitle
        holdHintView?.apply {
            text = holdHint
            setTextColor(ui.color(if (holdHintBad) R.color.bad else R.color.muted))
        }
        holdRing?.found = holdFound
    }

    private fun result(): View {
        val r = shown ?: return home()
        val tone = when {
            !r.result.good -> R.color.bad
            r.neutral -> R.color.soft
            else -> R.color.ok
        }
        return flowPage(appBar(r.label, { closeResult() }, close = true, titleSp = 16f, titleColor = ui.color(R.color.soft))) { col ->
            val badge = FrameLayout(this).apply {
                background = ui.oval(if (r.neutral && r.result.good) ui.color(R.color.s2) else Themes.withAlpha(ui.color(tone), 0x29))
                addView(ui.icon(when {
                    !r.result.good -> R.drawable.ic_k_x
                    r.neutral -> R.drawable.ic_k_info
                    else -> R.drawable.ic_k_check
                }, 48, ui.color(tone)), FrameLayout.LayoutParams(ui.dp(48), ui.dp(48), Gravity.CENTER))
            }
            col.addView(badge, ui.lp(ui.dp(96), ui.dp(96), top = 24, gravity = Gravity.CENTER_HORIZONTAL))
            col.addView(ui.text(r.result.title, 26f, ui.color(R.color.fg), 600).apply {
                gravity = Gravity.CENTER
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }, ui.lp(top = 20))
            col.addView(ui.text(r.result.subtitle, 15f, ui.color(R.color.soft)).apply { gravity = Gravity.CENTER }, ui.lp(top = 8))
            val rows = r.result.rows.filter { it.second.isNotBlank() }.map { (name, value) ->
                val uidRow = name == "UID"
                val mono = uidRow || value.startsWith("http") || value.startsWith("#")
                if (uidRow) {
                    val title = tagName(value)
                    if (title != null) ui.keyValue("Tag", title) else ui.keyValue(name, value, mono = true)
                } else {
                    ui.keyValue(name, value, mono = mono)
                }
            }
            if (rows.isNotEmpty()) col.addView(ui.card(rows), ui.lp(top = 24))
            if (r.log.isNotBlank()) {
                val head = ui.row(R.drawable.ic_k_code, getString(R.string.what_knurd_did), if (logOpen) "Tap to hide" else "Tap to show",
                    end = ui.icon(R.drawable.ic_k_chev, 18, ui.color(R.color.muted)).apply { rotation = if (logOpen) 90f else 0f }) {
                    logOpen = !logOpen
                    render()
                }
                val logCard = ui.card(listOf(head))
                if (logOpen) {
                    ui.inside(logCard).addView(codeBox(r.log.trimEnd()), ui.lp(start = 16, end = 16, bottom = 16))
                }
                col.addView(logCard, ui.lp(top = 12))
            }
            col.addView(ui.space(16, 1f), LinearLayout.LayoutParams(1, 0, 1f).apply { height = ui.dp(16) })
            val newUid = r.result.rows.firstOrNull { it.first == "UID" }?.second
            if (r.result.good && newUid != null && (action == Action.PROVISION || action == Action.CLAIM) && r.again != null) {
                col.addView(ui.button(if (tagName(newUid) == null) "Name this tag" else "Rename this tag", full = true) { renameTag(newUid) },
                    ui.lp(top = 16))
            }
            if (r.again != null) {
                col.addView(ui.button(r.again, Ui.Kind.OUTLINED, full = true) {
                    val pack = packCard
                    if (action == Action.CLAIM && pack != null && running == null) begin(Action.CLAIM, pack) else start(action)
                }, ui.lp(top = 8))
            }
            col.addView(ui.button(getString(R.string.copy_details), Ui.Kind.TEXT, icon = R.drawable.ic_k_copy) { copyDetails() },
                ui.lp(WRAP, WRAP, top = 4, gravity = Gravity.CENTER_HORIZONTAL))
            if (!resultFelt) {
                resultFelt = true
                root.post { feel(if (r.result.good) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.REJECT) }
            }
        }
    }

    // ---------------------------------------------------------------- tag, notifications, walkthrough

    private fun showTag(uid: String) {
        openTag = uid
        tagFrom = if (screen in TABS) screen else Screen.TAGS
        go(Screen.TAG)
    }

    private fun tagDetail(): View {
        val uid = openTag ?: return tags()
        val rename = ui.iconButton(R.drawable.ic_k_edit, "Rename") { renameTag(uid) }
        return subPage("", { go(tagFrom) }, actions = listOf(rename)) { col ->
            val s = snapshot
            val info = s?.tags?.firstOrNull { it.uid == uid }
            val mine = s?.taps?.filter { it.uid == uid }.orEmpty()
            noticeLine(col)
            val hero = ui.vertical().apply { gravity = Gravity.CENTER_HORIZONTAL }
            hero.addView(FrameLayout(this).apply {
                background = ui.rounded(ui.color(R.color.s2), 20f, ui.color(R.color.line))
                addView(ui.icon(TagIcons.of(info?.icon), 32, ui.color(R.color.fg)), FrameLayout.LayoutParams(ui.dp(32), ui.dp(32), Gravity.CENTER))
            }, LinearLayout.LayoutParams(ui.dp(72), ui.dp(72)))
            hero.addView(ui.text(tagTitle(uid), 22f, ui.color(R.color.fg), 600).apply {
                gravity = Gravity.CENTER
                isAccessibilityHeading = true
            }, ui.lp(WRAP, WRAP, top = 12))
            hero.addView(ui.text(uid, 12f, ui.color(R.color.muted), mono = true).apply { setTextIsSelectable(true) }, ui.lp(WRAP, WRAP, top = 2))
            val pills = ui.horizontal(8)
            if (info != null) pills.addView(ui.pill("Knura keys", ui.color(R.color.ok), R.drawable.ic_k_check))
            pills.addView(ui.pill("NTAG 424 DNA"))
            hero.addView(pills, ui.lp(WRAP, WRAP, top = 14))
            col.addView(hero, ui.lp(top = 4))

            val weekAgo = Instant.now().minus(Duration.ofDays(7))
            val stopped = mine.count { !it.ok }
            val kpis = ui.horizontal().apply {
                background = ui.rounded(ui.color(R.color.line), 12f)
                clipToOutline = true
            }
            kpis.addView(kpi("This week", mine.count { it.ok && it.time.isAfter(weekAgo) }.toString()), LinearLayout.LayoutParams(0, MATCH, 1f))
            kpis.addView(kpi("Tap number", info?.lastCounter?.let { "#$it" } ?: "–", mono = true),
                LinearLayout.LayoutParams(0, MATCH, 1f).apply { marginStart = 1 })
            kpis.addView(kpi("Stopped", stopped.toString(), color = if (stopped > 0) ui.color(R.color.bad) else null),
                LinearLayout.LayoutParams(0, MATCH, 1f).apply { marginStart = 1 })
            col.addView(kpis, ui.lp(top = 16))

            if (s != null) {
                col.addView(ui.section("Taps per day", note = "Last 14 days"), ui.lp(top = 12))
                val chart = ui.card()
                ui.inside(chart).addView(BarsView(this, ui.color(R.color.bar), ui.color(R.color.muted), labels = true).apply {
                    setValues(days(mine, 14), LocalDate.now(zone))
                }, ui.lp(height = ui.dp(120), top = 12, bottom = 8, start = 12, end = 12))
                col.addView(chart)
            }

            col.addView(ui.section("When it's tapped"), ui.lp(top = 12))
            val lastRan = mine.firstOrNull { it.ok }
            col.addView(ui.card(listOf(ui.row(R.drawable.ic_k_bolt, when {
                lastRan == null -> "No genuine taps yet"
                lastRan.actions == 0 -> "Last tap ran no actions"
                lastRan.actions == 1 -> "Last tap ran 1 action"
                else -> "Last tap ran ${lastRan.actions} actions"
            }, "Pick what it does on $where's dashboard", wrapSub = true,
                end = ui.icon(R.drawable.ic_k_ext, 16, ui.color(R.color.muted))) { open("https://docs.knura.io") })))

            col.addView(ui.section("Recent taps", note = if (mine.size == 1) "1 tap" else "${mine.size} taps"), ui.lp(top = 12))
            if (mine.isEmpty()) {
                col.addView(ui.card().also {
                    ui.inside(it).addView(emptyNote("No taps yet", if (s == null) "Unlock to see this tag's taps."
                        else "${where.replaceFirstChar { c -> c.uppercase() }} doesn't remember any taps from this tag."))
                })
            } else {
                col.addView(ui.card(mine.take(6).map { tap ->
                    val tone = ui.color(if (tap.ok) R.color.ok else R.color.bad)
                    ui.row(if (tap.ok) R.drawable.ic_k_phone else R.drawable.ic_k_warn, Words.result(tap.status),
                        Words.tapDetail(tap), titleColor = if (tap.ok) ui.color(R.color.fg) else tone,
                        iconTint = if (tap.ok) ui.color(R.color.soft) else tone,
                        end = ui.text(Words.short(tap.time, zone), 12f, ui.color(R.color.muted))) { tapSheet(tap) }
                }))
            }

            val buttons = ui.horizontal(8)
            buttons.addView(ui.button("Rename", Ui.Kind.TONAL, icon = R.drawable.ic_k_edit) { renameTag(uid) }, LinearLayout.LayoutParams(0, WRAP, 1f))
            buttons.addView(ui.button("Reset tag", Ui.Kind.DANGER, icon = R.drawable.ic_k_reset) { confirmReset() }, LinearLayout.LayoutParams(0, WRAP, 1f))
            col.addView(buttons, ui.lp(top = 16))
            if (s != null) updatedLine(col, s)
        }
    }

    private fun kpi(label: String, value: String, mono: Boolean = false, color: Int? = null): View = ui.vertical(2).apply {
        setBackgroundColor(ui.color(R.color.card))
        setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12))
        addView(ui.singleLine(ui.text(label, 12f, ui.color(R.color.muted))))
        addView(ui.singleLine(ui.text(value, if (mono) 17f else 20f, color ?: ui.color(R.color.fg), if (mono) 400 else 600, mono = mono)))
    }

    /** Genuine taps per day for the last [n] days, oldest first. */
    private fun days(taps: List<Snapshot.Tap>, n: Int): IntArray {
        val today = LocalDate.now(zone)
        val out = IntArray(n)
        for (t in taps) {
            if (!t.ok) continue
            val ago = Duration.between(t.time.atZone(zone).toLocalDate().atStartOfDay(), today.atStartOfDay()).toDays()
            if (ago in 0 until n) out[n - 1 - ago.toInt()]++
        }
        return out
    }

    /** Asks before a reset, which can't be undone from the phone. */
    private fun confirmReset() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Reset a tag?")
            .setMessage("Its keys go back to the factory ones. It stops working with Knura until you set it up again.")
            .setPositiveButton("Reset") { _, _ -> start(Action.RESET) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun addNotes(found: List<Note>) {
        if (found.isEmpty()) return
        notes = Note.merge(notes, found)
        prefs.edit().putString("notes", Note.listToJson(notes)).apply()
    }

    /** Opens the notifications and marks them read; the screen still shows which were new. */
    private fun openNotes() {
        notesShown = notes
        notes = notes.map { it.copy(unread = false) }
        prefs.edit().putString("notes", Note.listToJson(notes)).apply()
        go(Screen.NOTES)
    }

    private fun notifications(): View {
        val clear = ui.button("Clear all", Ui.Kind.TEXT, small = true) {
            notes = emptyList()
            notesShown = emptyList()
            prefs.edit().remove("notes").apply()
            render()
        }
        return subPage("Notifications", { go(Screen.HOME) }, actions = if (notesShown.isEmpty()) emptyList() else listOf(clear)) { col ->
            if (notesShown.isEmpty()) {
                val box = ui.vertical().apply { gravity = Gravity.CENTER_HORIZONTAL; setPadding(ui.dp(16), ui.dp(64), ui.dp(16), 0) }
                box.addView(ui.iconBox(R.drawable.ic_k_bell, 56, 24, ui.color(R.color.soft), ui.color(R.color.s3), 28f))
                box.addView(ui.text("You're all caught up", 15f, ui.color(R.color.fg), 600), ui.lp(WRAP, WRAP, top = 12))
                box.addView(ui.text("Stopped taps, new tags and tokens, and $where going offline show up here.", 14f, ui.color(R.color.muted))
                    .apply { gravity = Gravity.CENTER }, ui.lp(top = 4))
                col.addView(box)
            } else {
                col.addView(ui.card(notesShown.map { n ->
                    val (icon, tint) = when (n.kind) {
                        Note.Kind.BAD -> R.drawable.ic_k_warn to ui.color(R.color.bad)
                        Note.Kind.WARN -> R.drawable.ic_k_warn to ui.color(R.color.warn)
                        Note.Kind.OK -> R.drawable.ic_k_tag to ui.color(R.color.soft)
                        Note.Kind.INFO -> R.drawable.ic_k_key to ui.color(R.color.soft)
                    }
                    ui.row(icon, n.title, n.body, iconTint = tint, wrapSub = true,
                        end = ui.text(Words.short(n.time, zone), 12f, ui.color(R.color.muted))).apply {
                        gravity = Gravity.TOP
                        if (n.unread) contentDescription = "New. ${n.title}. ${n.body}"
                    }
                }))
            }
            col.addView(ui.text("The app checks $where when you open it. Alerts while the app is closed need a server update that is still to come.",
                12f, ui.color(R.color.muted)), ui.lp(top = 12, start = 4))
        }
    }

    private fun startWalk() {
        walkStep = 0
        walking = false
        notice = null
        screen = Screen.WALK
        render()
    }

    /** Leaves the walkthrough for good; [show] goes home, otherwise the caller picks the screen. */
    private fun endWalk(show: Boolean = true) {
        walking = false
        prefs.edit().putBoolean("walked", true).apply()
        if (show) showHome(null)
    }

    private fun walk(): View {
        val step = walkStep.coerceIn(0, 4)
        val steps = listOf(
            Triple(R.drawable.ic_k_tag, "Get a blank tag", "Any NTAG 424 DNA tag works, including the round ones from a Knura pack."),
            Triple(R.drawable.ic_k_key, "Set it up", "Hold it to the back of your phone. $where writes the tag its own keys, and they never touch the phone."
                .replaceFirstChar { it.uppercase() }),
            Triple(R.drawable.ic_k_sticker, "Stick it where you'll tap it", "A desk, a shelf or next to a lamp. Peel off the back and press firmly for a few seconds."),
            Triple(R.drawable.ic_k_bolt, "Choose what it does", if (hosted) "On your account's dashboard, turn on an action for the tag, like a webhook. Change it any time."
                else "On your server's dashboard, turn on an action for the tag, like a light in Home Assistant or a webhook. Change it any time."),
            Triple(R.drawable.ic_k_nfc, "Give it a try", "Tap the tag with your phone. When the check turns green, $where has checked it."),
        )
        val skip = ui.button("Skip", Ui.Kind.TEXT, small = true) { endWalk() }
        val bar = appBar("Step ${step + 1} of 5", { endWalk() }, close = true, actions = listOf(skip), titleSp = 14f, titleColor = ui.color(R.color.muted))
        return flowPage(bar) { col ->
            val dots = ui.horizontal(6)
            for (i in 0..4) {
                dots.addView(View(this).apply { background = ui.rounded(ui.color(if (i <= step) R.color.accent else R.color.line_strong), 2f) },
                    LinearLayout.LayoutParams(ui.dp(20), ui.dp(4)))
            }
            dots.contentDescription = "Step ${step + 1} of 5"
            col.addView(dots)
            val art = FrameLayout(this).apply { background = ui.rounded(ui.color(R.color.card), 20f, if (ui.night) null else ui.color(R.color.line)) }
            art.addView(ui.iconBox(steps[step].first, 120, 48, ui.color(R.color.soft), ui.color(R.color.s3), 60f).apply {
                background = ui.oval(ui.color(R.color.s3), ui.color(R.color.line_strong))
            }, FrameLayout.LayoutParams(ui.dp(120), ui.dp(120), Gravity.CENTER))
            col.addView(art, ui.lp(height = ui.dp(220), top = 20))
            col.addView(ui.text(steps[step].second, 26f, ui.color(R.color.fg), 600).apply {
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }, ui.lp(top = 28))
            col.addView(ui.text(steps[step].third, 15f, ui.color(R.color.soft)), ui.lp(top = 10))
            if (step == 3) {
                col.addView(ui.button("How to set actions", Ui.Kind.TEXT, icon = R.drawable.ic_k_ext) { open("https://docs.knura.io") },
                    ui.lp(WRAP, WRAP, top = 4))
            }
            noticeLine(col)
            col.addView(ui.space(16, 1f), LinearLayout.LayoutParams(1, 0, 1f).apply { height = ui.dp(16) })
            val buttons = ui.horizontal(8)
            if (step > 0) buttons.addView(ui.button("Back", Ui.Kind.OUTLINED, full = true) { walkStep--; render() })
            val (label, next) = when (step) {
                1 -> "Set up a tag now" to { walking = true; start(Action.PROVISION) }
                4 -> getString(R.string.check_a_tap) to { walking = true; start(Action.TAP) }
                else -> "Continue" to { walkStep++; render() }
            }
            buttons.addView(ui.button(label, full = true) { next() }, LinearLayout.LayoutParams(0, WRAP, 1f))
            col.addView(buttons, ui.lp(top = 16))
            if (step == 1 || step == 4) {
                col.addView(ui.button(if (step == 1) "Already set it up? Skip this step" else "Done for now", Ui.Kind.TEXT) {
                    if (step == 1) { walkStep = 2; render() } else endWalk()
                }, ui.lp(WRAP, WRAP, top = 4, gravity = Gravity.CENTER_HORIZONTAL))
            }
        }
    }

    private fun cancelHold() {
        stop()
        if (walking) {
            walking = false
            notice = null
            screen = Screen.WALK
            render()
        } else {
            notice = "Cancelled."
            noticeBad = false
            screen = if (holdUnder in TABS || holdUnder == Screen.TAG) holdUnder else Screen.HOME
            if (!vault.isPaired()) screen = Screen.WELCOME
            render()
        }
    }

    private fun closeResult() {
        forgetPackCard()
        if (walking) {
            walking = false
            screen = Screen.WALK
            render()
        } else {
            showHome(null)
        }
    }

    // ---------------------------------------------------------------- settings

    private fun openSettings() {
        settingsFrom = if (screen in TABS) screen else Screen.HOME
        go(Screen.SETTINGS)
    }

    /** Vibration, unless it is turned off in Settings. */
    private fun feel(constant: Int) {
        if (prefs.getBoolean("haptics", true)) root.performHapticFeedback(constant)
    }

    private fun settings(): View = subPage("Settings", { go(settingsFrom) }) { col ->
        noticeLine(col)
        col.addView(ui.card(listOf(ui.row(R.drawable.ic_k_user, "Your name", prefs.getString("name", null) ?: "Not set") { editName() })),
            ui.lp(top = 4))

        col.addView(ui.section("Appearance"), ui.lp(top = 12))
        val look = ui.card()
        val inner = ui.inside(look)
        val chooser = ui.vertical(4).apply { setPadding(ui.dp(16), ui.dp(12), ui.dp(16), ui.dp(8)) }
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            if (Themes.alwaysDark) {
                chooser.addView(ui.text("Midnight is always dark.", 13f, ui.color(R.color.muted)), ui.lp(bottom = 4))
            } else {
                val chosen = prefs.getString("theme", "system")
                chooser.addView(chipGroup(listOf("dark" to "Dark", "light" to "Light", "system" to "Match phone").map { (key, word) ->
                    ui.chip(word, key == chosen) { chooseTheme(key) }
                }))
            }
        }
        val chosenLook = prefs.getString("look", "default")
        chooser.addView(chipGroup(Themes.LOOKS.map { (id, name) -> ui.chip(name, id == chosenLook, tick = false) { pickLook(id) } }))
        inner.addView(chooser)
        if (chosenLook == "custom") inner.addView(accentRow())
        val holidaysOn = prefs.getBoolean("holidays", true)
        inner.addView(ui.line(), ui.lp(height = 1))
        inner.addView(switchRow(R.drawable.ic_k_sticker, "Holiday themes by date",
            if (holidaysOn) Holidays.status(LocalDate.now(zone)) else "Off. Pick a holiday below to keep it on.", holidaysOn) { on ->
            prefs.edit().putBoolean("holidays", on).apply()
            render()
        })
        val today = LocalDate.now(zone)
        val holidays = ui.vertical(8).apply { setPadding(ui.dp(16), 0, ui.dp(16), ui.dp(14)) }
        holidays.addView(chipGroup(Holidays.Holiday.values().map { h -> ui.chip(h.label, h.id == chosenLook) { pickLook(h.id) } }))
        holidays.addView(ui.text("Tap one to keep it on all year. " + Holidays.Holiday.values().joinToString(", ") { h ->
            h.label + " " + Holidays.dates(h, today) }.let { d -> "Dates: $d." }, 12f, ui.color(R.color.muted)))
        inner.addView(holidays)
        col.addView(look)

        col.addView(ui.section("Feel"), ui.lp(top = 12))
        col.addView(ui.card(listOf(switchRow(R.drawable.ic_k_vib, "Vibration", "When a tag is found and on the result",
            prefs.getBoolean("haptics", true)) { on -> prefs.edit().putBoolean("haptics", on).apply() })))

        col.addView(ui.section(if (hosted) "Account" else "Server"), ui.lp(top = 12))
        col.addView(ui.card(listOf(
            ui.row(if (hosted) R.drawable.ic_k_cloud else R.drawable.ic_k_server, if (hosted) "Hosted account" else "Your server", address().ifEmpty { "Not paired" },
                titleMono = false) { go(Screen.SERVER) },
            ui.row(R.drawable.ic_k_x, if (hosted) "Forget this account" else "Forget this server", "Pair again with a new code") { confirmForget() },
        )))

        col.addView(ui.section("Help"), ui.lp(top = 12))
        val ext = { ui.icon(R.drawable.ic_k_ext, 16, ui.color(R.color.muted)) }
        col.addView(ui.card(listOf(
            ui.row(R.drawable.ic_k_walk, "First-tag walkthrough", "Five quick steps, start to first tap") { startWalk() },
            ui.row(R.drawable.ic_k_help, "Help and docs", "docs.knura.io", end = ext()) { open("https://docs.knura.io") },
            ui.row(R.drawable.ic_k_code, "Source code", "Open source, Apache-2.0", end = ext()) { open("https://github.com/knura-dev/knura") },
            ui.row(R.drawable.ic_k_gear, "Android settings", "Permissions and notifications", end = ext()) {
                startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
            },
        )))
        val version = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "?"
        } catch (e: Exception) {
            "?"
        }
        col.addView(ui.text("Knura app $version", 12f, ui.color(R.color.muted)).apply { gravity = Gravity.CENTER }, ui.lp(top = 20))
    }

    private fun open(url: String) = startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    /** Chips that wrap onto more lines. */
    private fun chipGroup(chips: List<View>): ChipGroup = ChipGroup(this).apply {
        chipSpacingHorizontal = ui.dp(8)
        chipSpacingVertical = ui.dp(4)
        for (c in chips) addView(c)
    }

    private fun switchRow(icon: Int, title: String, hint: String, on: Boolean, changed: (Boolean) -> Unit): View {
        val sw = ui.switch(on, title, changed)
        return ui.row(icon, title, hint, end = sw, wrapSub = true).apply {
            background = ui.ripple()
            setOnClickListener { sw.toggle() }
        }
    }

    /** The six accents for Your color, as round swatches. */
    private fun accentRow(): View {
        val chosen = prefs.getString("accent", "orange")
        val row = ui.horizontal(10).apply { setPadding(ui.dp(16), ui.dp(4), ui.dp(16), ui.dp(14)) }
        for (a in Themes.ACCENTS) {
            val on = a.id == chosen
            val dot = View(this).apply {
                contentDescription = a.label
                if (on) stateDescription = "Selected"
                background = ui.oval(if (ui.night || Themes.alwaysDark) a.dark else a.light).apply {
                    setStroke(ui.dp(2), if (on) ui.color(R.color.fg) else Color.TRANSPARENT)
                }
                foreground = ui.ripple(16f)
                isClickable = true
                setOnClickListener {
                    prefs.edit().putString("accent", a.id).apply()
                    render()
                }
            }
            row.addView(dot, LinearLayout.LayoutParams(ui.dp(32), ui.dp(32)))
        }
        return row
    }

    private fun pickLook(id: String) {
        val now = prefs.getString("look", "default")
        // Tapping the holiday you already picked goes back to Default.
        prefs.edit().putString("look", if (id == now && Holidays.Holiday.byId(id) != null) "default" else id).apply()
        render()
    }

    private fun chooseTheme(key: String) {
        prefs.edit().putString("theme", key).apply()
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            getSystemService(android.app.UiModeManager::class.java).setApplicationNightMode(when (key) {
                "light" -> android.app.UiModeManager.MODE_NIGHT_NO
                "dark" -> android.app.UiModeManager.MODE_NIGHT_YES
                else -> android.app.UiModeManager.MODE_NIGHT_AUTO
            })
        }
        render()
    }

    // ---------------------------------------------------------------- small parts

    /** The icon picked for the tag on the server's dashboard, or the plain tag icon. */
    private fun tagIcon(uid: String?): Int = TagIcons.of(uid?.let { u -> snapshot?.tags?.firstOrNull { it.uid == u }?.icon })
    // ---------------------------------------------------------------- tag names (shared with the server)

    private fun tagNames(): JSONObject = json(prefs.getString("tagNames", "{}"))

    private fun json(text: String?): JSONObject = try {
        JSONObject(text ?: "{}")
    } catch (e: org.json.JSONException) {
        JSONObject()
    }

    private fun tagName(uid: String): String? = tagNames().optString(uid, "").ifEmpty { null }

    private val namesLock = Any()

    /** Reads the names and the renames still to send, lets [change] edit them, and saves them. */
    private fun <T> editNames(change: (TagNames) -> T): T = synchronized(namesLock) {
        val names = TagNames(tagNames(), json(prefs.getString("tagNamesPending", "{}")))
        val result = change(names)
        prefs.edit().putString("tagNames", names.names.toString())
            .putString("tagNamesPending", names.pending.toString()).commit()
        result
    }

    /**
     * Shares tag names with a server that keeps them too (knurd or a hosted account): sends renames made on
     * this phone, then takes the server's names for the rest. The newest change wins; see [TagNames].
     * Runs on the worker; a rename that can't be sent now waits for the next refresh.
     */
    private fun syncNames(knurd: KnurdClient, tags: List<Snapshot.TagInfo>) {
        if (tags.none { it.shared }) return
        val uids = tags.map { it.uid }
        val toSend = editNames { names ->
            if (!prefs.getBoolean("tagNamesShared", false)) {
                names.shareOldNames(uids)
                prefs.edit().putBoolean("tagNamesShared", true).apply()
            }
            names.toSend(uids)
        }
        val answers = mutableListOf<Pair<TagNames.Send, KnurdClient.Reply>>()
        try {
            for (send in toSend) answers += send to knurd.post("/v1/tags/" + send.uid, send.body())
        } catch (e: IOException) {
            // Offline partway: the rest wait for the next refresh.
        }
        editNames { names ->
            for ((send, reply) in answers) {
                when (reply.code) {
                    200 -> names.sent(send, if (reply.json.isNull("name")) null else reply.json.optString("name"))
                    404 -> names.dropped(send.uid)
                }
            }
            names.forgetGone(uids)
            names.adopt(tags)
        }
    }

    /** A tag's name, or "Tag" and the end of its UID, as the dashboards name an unnamed tag. */
    private fun tagTitle(uid: String): String = Words.tagTitle(uid, tagName(uid))

    private fun sortedTags(s: Snapshot): List<Snapshot.TagInfo> =
        s.tags.sortedByDescending { s.lastTap(it.uid)?.time ?: Instant.EPOCH }

    private fun renameTag(uid: String) {
        val shared = snapshot?.tags?.firstOrNull { it.uid == uid }?.shared == true
        val (field, input) = textInput(tagName(uid) ?: "", "Name", if (shared) "The dashboard shows the same name." else "The name stays on this phone.")
        MaterialAlertDialogBuilder(this)
            .setTitle(if (tagName(uid) == null) "Name this tag" else "Rename tag")
            .setView(field)
            .setPositiveButton("Save") { _, _ ->
                val name = input.text.toString()
                worker.execute {
                    editNames { it.rename(uid, name, shared, System.currentTimeMillis()) }
                    ui {
                        Widgets.refresh(this)
                        render()
                        // Send it now if the app is unlocked; otherwise on the next refresh.
                        if (shared && session != null) refresh()
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun editName() {
        val (field, input) = textInput(prefs.getString("name", "") ?: "", "Your name", "Shown on your avatar in the app bar.")
        MaterialAlertDialogBuilder(this)
            .setTitle("What should Knura call you?")
            .setView(field)
            .setPositiveButton("Save") { _, _ ->
                val name = input.text.toString().trim().take(30)
                prefs.edit().apply { if (name.isEmpty()) remove("name") else putString("name", name) }.apply()
                render()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /** An outlined Material text field for a dialog, padded to the dialog's edges, and its input. */
    private fun textInput(value: String, label: String, help: String? = null, mono: Boolean = false,
                          type: Int = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES): Pair<View, EditText> {
        val layout = TextInputLayout(this).apply {
            hint = label
            if (help != null) helperText = help
            boxStrokeColor = ui.color(R.color.accent)
            setBoxCornerRadii(ui.dp(8).toFloat(), ui.dp(8).toFloat(), ui.dp(8).toFloat(), ui.dp(8).toFloat())
        }
        val input = TextInputEditText(layout.context).apply {
            setText(value)
            inputType = type
            isSingleLine = true
            typeface = ui.font(400, mono)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setSelection(text?.length ?: 0)
        }
        layout.addView(input)
        val box = FrameLayout(this).apply { setPadding(ui.dp(24), ui.dp(12), ui.dp(24), 0) }
        box.addView(layout)
        return box to input
    }

    private fun copyDetails() {
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Knura", details))
        // Android 13+ shows its own "Copied" message.
    }

    // ---------------------------------------------------------------- moving between screens

    /** The home screen when paired, the welcome screen when not, with an optional [text] notice. */
    private fun showHome(text: String?, bad: Boolean = false) {
        walking = false
        notice = text
        noticeBad = bad
        screen = if (vault.isPaired()) Screen.HOME else Screen.WELCOME
        render()
    }

    private fun showResult(label: String, result: TagResults.Result, logText: String, again: String?, neutral: Boolean = false) {
        shown = Shown(label, result, logText, again, neutral)
        resultFelt = false
        logOpen = false
        details = buildString {
            append(result.title).append('\n').append(result.subtitle).append('\n')
            for ((name, value) in result.rows) append(name).append(": ").append(value).append('\n')
            if (logText.isNotBlank()) append('\n').append(logText.trimEnd())
        }
        screen = Screen.RESULT
        notice = null
        render()
    }

    // ---------------------------------------------------------------- pairing

    private fun scanPairingCode() {
        val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        GmsBarcodeScanning.getClient(this, options).startScan()
            .addOnSuccessListener { barcode ->
                val scanned = try {
                    Pairing.parse(barcode.rawValue ?: "")
                } catch (e: IllegalArgumentException) {
                    showHome(e.message, bad = true)
                    return@addOnSuccessListener
                }
                pairHosted = scanned.hosted
                pairUrl = scanned.url
                notice = null
                if (!scanned.needsToken) {
                    pairStep = 2
                    screen = Screen.PAIRING
                    render()
                    savePairing(scanned)
                    return@addOnSuccessListener
                }
                // A one-time code: swap it for the token first, then save that.
                pairStep = 1
                screen = Screen.PAIRING
                render()
                worker.execute {
                    val pairing = try {
                        KnurdClient(scanned).pair()
                    } catch (e: IOException) {
                        ui { showHome("Couldn't pair: ${e.message}. Make a new pairing code and scan it.", bad = true) }
                        return@execute
                    } catch (e: IllegalArgumentException) {
                        ui { showHome("Couldn't pair: ${e.message}", bad = true) }
                        return@execute
                    } catch (e: org.json.JSONException) {
                        ui { showHome("Couldn't pair: the server's answer didn't make sense", bad = true) }
                        return@execute
                    }
                    ui {
                        pairStep = 2
                        if (screen == Screen.PAIRING) render()
                        savePairing(pairing)
                    }
                }
            }
            .addOnFailureListener { e -> showHome("Couldn't scan: ${e.message}", bad = true) }
    }

    /** Unlocks and keeps [pairing], whose token is ready, then loads the server's status. */
    private fun savePairing(pairing: Pairing) {
        unlock("Unlock to save the pairing") {
            try {
                vault.save(pairing)
                // A new pairing gets new tap keys; they go to the server with the first refresh.
                forgetTapKeys()
            } catch (e: Exception) {
                showHome("Couldn't save the pairing: ${e.message}. Does this phone have a screen lock?", bad = true)
                return@unlock
            }
            snapshot = null
            // Names stay; a newly paired account gets them as names from before (its own win).
            prefs.edit().remove("snapshot").remove("tagNamesPending").remove("tagNamesShared").apply()
            link = Link.UNKNOWN
            val fresh = KnurdClient(pairing)
            session = fresh
            offerWalk = true
            showHome("Paired. Pick what to do with a tag.")
            load(fresh)
        }
    }

    private fun confirmForget() {
        MaterialAlertDialogBuilder(this)
            .setTitle(if (hosted) "Forget this account?" else "Forget this server?")
            .setMessage("This phone forgets the address and its token. Your tags and $where aren't changed. To use them again, pair with a new code.")
            .setPositiveButton("Forget") { _, _ -> forgetServer() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun forgetServer() {
        vault.forget()
        forgetTapKeys()
        session = null
        snapshot = null
        notes = emptyList()
        prefs.edit().remove("notes").remove("link").apply()
        link = Link.UNKNOWN
        prefs.edit().remove("snapshot").remove("tagNamesPending").remove("tagNamesShared").apply()
        Widgets.refresh(this)
        showHome(null)
    }

    /** Asks for fingerprint or screen lock, then runs [then] on the main thread. */
    private fun unlock(title: String, then: () -> Unit) {
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                then()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                showHome("Not unlocked: $errString", bad = true)
            }
        }
        try {
            BiometricPrompt.Builder(this)
                .setTitle(title)
                .setAllowedAuthenticators(Authenticators.BIOMETRIC_STRONG or Authenticators.DEVICE_CREDENTIAL)
                .build()
                .authenticate(CancellationSignal(), mainExecutor, callback)
        } catch (e: RuntimeException) {
            showHome("Couldn't ask for your fingerprint or screen lock: ${e.message}", bad = true)
        }
    }

    /** The saved pairing as a client, or null after saying what went wrong. */
    private fun knurd(): KnurdClient? = try {
        KnurdClient(vault.load())
    } catch (e: Exception) {
        showHome("Couldn't read the pairing (${e.message}). Forget this server and pair again.", bad = true)
        null
    }

    // ---------------------------------------------------------------- the server's status, tags and taps

    /** Loads the latest from the server, asking to unlock only if the app isn't unlocked already. */
    private fun refresh() {
        if (!vault.isPaired() || loading || running != null) return
        val open = session
        if (open != null) {
            load(open)
            return
        }
        unlock("Unlock to see your server") {
            val knurd = knurd() ?: return@unlock
            session = knurd
            load(knurd)
        }
    }

    /** Reads status, tags, taps and tokens in one go, and keeps them as the new [snapshot]. */
    private fun load(knurd: KnurdClient) {
        loading = true
        if (screen in TABS) render()
        worker.execute {
            var next: Snapshot? = null
            var error: String? = null
            var offline = false
            try {
                val status = knurd.get("/v1/status")
                if (status.code != 200) {
                    error = "The server said no: " + status.json.optString("detail", "status ${status.code}")
                } else {
                    val tags = knurd.get("/v1/tags")
                    // knurd keeps up to 200 taps and a hosted account up to 100; ask for the most either allows.
                    var taps = knurd.get("/v1/taps?limit=200")
                    if (taps.code == 400) taps = knurd.get("/v1/taps?limit=100")
                    // A hosted account may not list tokens; the Server tab leaves that part out then.
                    val tokens = try {
                        knurd.get("/v1/tokens").takeIf { it.code == 200 }?.json
                    } catch (e: IOException) {
                        null
                    }
                    val read = Snapshot.of(Instant.now(), status.json, tags.json.takeIf { tags.code == 200 },
                        taps.json.takeIf { taps.code == 200 }, tokens)
                    if (tags.code == 200) syncNames(knurd, read.tags)
                    sendTapKeys(knurd)
                    next = read
                }
            } catch (e: IOException) {
                offline = true
                error = explain(e, knurd.url)
            } catch (e: org.json.JSONException) {
                error = "The server's answer didn't make sense: ${e.message}"
            }
            ui {
                loading = false
                val fresh = next
                if (fresh != null) {
                    val found = Note.changes(snapshot, fresh) { tagName(it) }.toMutableList()
                    offlineSince?.let { since ->
                        val minutes = java.time.Duration.between(since, fresh.at).toMinutes()
                        found += Note(Note.Kind.OK, "Server is back online",
                            "It answered again after " + (if (minutes < 1) "less than a minute" else if (minutes == 1L) "1 minute" else "$minutes minutes") + " offline.", fresh.at)
                    }
                    offlineSince = null
                    addNotes(found)
                    snapshot = fresh
                    link = Link.ONLINE
                    linkError = null
                    prefs.edit().putString("snapshot", fresh.toJson().toString()).putString("link", link.name).apply()
                    Widgets.refresh(this)
                    if (offerWalk && fresh.tags.isEmpty() && !prefs.getBoolean("walked", false) && screen == Screen.HOME) {
                        offerWalk = false
                        startWalk()
                        return@ui
                    }
                    offerWalk = false
                } else if (offline) {
                    if (link != Link.OFFLINE) {
                        val now = Instant.now()
                        offlineSince = now
                        addNotes(listOf(Note(Note.Kind.WARN, "Server went offline",
                            "${knurd.url.removePrefix("https://")} stopped answering at ${Words.clock(now, zone)}.", now)))
                    }
                    link = Link.OFFLINE
                    linkError = error
                    prefs.edit().putString("link", link.name).apply()
                    Widgets.refresh(this)
                } else if (error != null && screen in TABS) {
                    notice = error
                    noticeBad = true
                }
                if (screen in TABS) render()
            }
        }
    }

    /** Removes a token after asking, like knurctl admin token remove. */
    private fun confirmRemove(name: String, isThisPhone: Boolean) {
        val warning = if (isThisPhone) "This phone's own token: the app won't reach the server again until you pair it again."
        else "Whatever uses it (a phone or a knurctl creds file) stops working right away."
        MaterialAlertDialogBuilder(this)
            .setTitle("Remove token \"$name\"?")
            .setMessage(warning)
            .setPositiveButton("Remove") { _, _ -> withSession { knurd -> remove(knurd, name, isThisPhone) } }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun remove(knurd: KnurdClient, name: String, isThisPhone: Boolean) {
        worker.execute {
            var removed = false
            val text = try {
                val reply = knurd.delete("/v1/tokens/$name")
                removed = reply.code == 200
                if (removed) "Removed token \"$name\". The server refuses it from now on."
                else "The server said no: " + reply.json.optString("detail", "status ${reply.code}")
            } catch (e: IOException) {
                explain(e, knurd.url)
            }
            ui {
                if (isThisPhone && removed) {
                    forgetServer()
                    return@ui
                }
                notice = text
                noticeBad = !removed
                if (removed) load(knurd) else render()
            }
        }
    }

    /** Runs [then] with the unlocked server, asking to unlock first if needed. */
    private fun withSession(then: (KnurdClient) -> Unit) {
        val open = session
        if (open != null) {
            then(open)
            return
        }
        unlock("Unlock to use your server") {
            val knurd = knurd() ?: return@unlock
            session = knurd
            then(knurd)
        }
    }

    // ---------------------------------------------------------------- tag sessions

    private fun start(a: Action) {
        val adapter = nfc ?: return
        if (running != null) return
        if (!vault.isPaired()) return
        if (!adapter.isEnabled) {
            showHome("NFC is off. Turn it on in Settings, then try again.", bad = true)
            return
        }
        forgetPackCard()
        action = a
        if (a == Action.CLAIM) {
            askForClaim { card -> begin(a, card) }
        } else {
            begin(a, null)
        }
    }

    private fun begin(a: Action, card: ClaimCodes.Claim?) {
        unlock("Unlock to use your server") {
            val knurd = knurd() ?: return@unlock
            session = knurd
            claim = card
            // A new tag has factory keys; a tag being reset was most likely set up by Knura.
            from = when (a) {
                Action.PROVISION -> "factory"
                Action.RESET -> "knura"
                Action.CLAIM -> "claim"
                else -> null
            }
            // Last: a tag arriving on the worker thread starts relaying once running is set.
            client = knurd
            running = a
            action = a
            holdTitle = getString(R.string.hold_title)
            holdHint = getString(R.string.hold_hint)
            holdHintBad = false
            holdFound = false
            notice = null
            if (screen != Screen.HOLD) holdUnder = if (screen == Screen.RESULT) Screen.HOME else screen
            screen = Screen.HOLD
            render()
            // NFC may have been turned on since the app came to the front.
            listenForTags()
        }
    }

    private fun hint(text: String, bad: Boolean) {
        holdHint = text
        holdHintBad = bad
        updateHold()
    }

    /** Gets the code from a claim card, by its QR code or typed in, then runs [then] with it. */
    private fun askForClaim(then: (ClaimCodes.Claim) -> Unit) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.claim_title)
            .setMessage(R.string.claim_how)
            .setPositiveButton(R.string.claim_scan) { _, _ -> scanClaim(then) }
            .setNeutralButton(R.string.claim_type) { _, _ -> typeClaim(then) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun scanClaim(then: (ClaimCodes.Claim) -> Unit) {
        val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        GmsBarcodeScanning.getClient(this, options).startScan()
            .addOnSuccessListener { barcode -> readClaim(barcode.rawValue ?: "", then) }
            .addOnFailureListener { e -> showHome("Couldn't scan: ${e.message}", bad = true) }
    }

    private fun typeClaim(then: (ClaimCodes.Claim) -> Unit) {
        val (field, input) = textInput("", "Claim code", getString(R.string.claim_code_hint), mono = true,
            type = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.claim_title)
            .setView(field)
            .setPositiveButton(R.string.claim_continue) { _, _ -> readClaim(input.text.toString(), then) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun readClaim(text: String, then: (ClaimCodes.Claim) -> Unit) {
        val card = try {
            ClaimCodes.parse(text)
        } catch (e: IllegalArgumentException) {
            showHome(e.message, bad = true)
            return
        }
        then(card)
    }

    /**
     * Reader mode for as long as the app is in front: every tag comes to the app, and Android
     * doesn't open the tag's link in the browser, even when the tag is already at the phone
     * before a session or while the unlock prompt is up. Tags only do something during a session.
     */
    private fun listenForTags() {
        val adapter = nfc ?: return
        if (!adapter.isEnabled) return
        adapter.enableReaderMode(this, { tag -> worker.execute { onTag(tag) } },
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK, null)
    }

    /** On the worker thread. */
    private fun onTag(tag: Tag) {
        if (running != null) {
            relay(tag)
        } else if (tapRoute() != null && screen in TABS) {
            // Not setting a tag up: a tap of one of this server's tags, signed by this phone.
            val link = TagLink.read(tag)
            if (link == null || !sendSignedTap(link, launched = false)) {
                ui {
                    notice = "Choose what to do first, then hold the tag."
                    noticeBad = false
                    render()
                }
            }
        } else {
            ui {
                if (screen == Screen.HOME) {
                    notice = "Choose what to do first, then hold the tag."
                    noticeBad = false
                    render()
                }
            }
        }
    }

    /** Ends the session; tags are ignored again until the next one. The caller picks the next screen. */
    private fun stop() {
        client = null
        running = null
        claim = null
    }

    /** Runs one session with knurd for this tag. On the worker thread. */
    private fun relay(tag: Tag) {
        val knurd = client ?: return
        val a = running ?: return
        val keys = from
        val card = claim
        val uid = tag.id.toHex()
        if (a == Action.CLAIM && card?.uid != null && card.uid != uid) {
            ui { hint("This isn't the tag from the claim card: the card is for ${card.uid}, this tag is $uid.", bad = true) }
            return
        }
        val isoDep = IsoDep.get(tag)
        if (isoDep == null) {
            ui { hint("This tag isn't an NTAG 424 DNA (it has no ISO-DEP). Try another tag.", bad = true) }
            return
        }
        ui {
            holdTitle = getString(R.string.hold_found)
            holdFound = true
            hint(a.doing.replaceFirstChar { it.uppercase() } + "…", bad = false)
            feel(HapticFeedbackConstants.CLOCK_TICK)
        }
        val lines = StringBuilder()
        try {
            isoDep.connect()
            isoDep.timeout = 5000
            val start = JSONObject().put("action", a.api).put("uid", uid)
            if (keys != null) {
                start.put("from", keys)
            }
            if (card != null) {
                start.put("claim", card.code)
            }
            var reply = knurd.post("/v1/nfc/sessions", start)
            while (true) {
                collect(lines, reply.json.optJSONArray("log"))
                if (reply.code != 200) {
                    fail(a, reply.json.optString("detail", "knurd answered ${reply.code}"), lines)
                    return
                }
                when (reply.json.optString("status")) {
                    "command" -> {
                        val command = reply.json.getString("command").hexToBytes()
                        val answer = try {
                            JSONObject().put("response", isoDep.transceive(command).toHex())
                        } catch (e: IOException) {
                            JSONObject().put("error", e.message ?: "tag lost")
                        }
                        reply = knurd.post("/v1/nfc/sessions/" + reply.json.getString("session"), answer)
                    }
                    "done" -> {
                        val result = TagResults.describe(if (a == Action.CLAIM) "claim" else a.api,
                            reply.json.getJSONObject("result"))
                        ui {
                            stop()
                            if (walking && a == Action.PROVISION && result.good) {
                                // The walkthrough's tag has its keys: on to choosing what it does.
                                walkStep = 2
                                screen = Screen.WALK
                                render()
                                feel(HapticFeedbackConstants.CONFIRM)
                                session?.let { load(it) }
                                return@ui
                            }
                            if (walking && a == Action.TAP) endWalk(show = false)
                            if (a == Action.CLAIM && card != null && card.pack) {
                                // A pack card: keep it, so the next tag of the pack needs no new scan.
                                packCard = card
                                packClaimed++
                                showResult(packLabel(), result, lines.toString(), getString(R.string.claim_next))
                            } else {
                                showResult(a.label, result, lines.toString(), a.again,
                                    neutral = a == Action.INFO || a == Action.RESET)
                            }
                            // The tag's tap or new keys show up in the tabs without another unlock.
                            session?.let { load(it) }
                        }
                        return
                    }
                    else -> {
                        fail(a, reply.json.optString("detail", "unknown error"), lines)
                        return
                    }
                }
            }
        } catch (e: IOException) {
            fail(a, explain(e, knurd.url), lines)
        } finally {
            try {
                isoDep.close()
            } catch (e: IOException) {
                // Already gone.
            }
        }
    }

    // ---------------------------------------------------------------- signed taps

    /** Where this phone's server takes signed taps, once it has this phone's tap keys; or null. */
    private fun tapRoute(): SignedTap.Route? = try {
        prefs.getString("tapRoute", null)?.let { SignedTap.Route.fromJson(JSONObject(it)) }
    } catch (e: org.json.JSONException) {
        null
    }

    private fun forgetTapKeys() {
        try {
            tapKeys.delete()
        } catch (e: Exception) {
            // Nothing to delete.
        }
        prefs.edit().remove("tapRoute").apply()
    }

    /**
     * Makes sure the server has this phone's tap keys, and notes where it takes signed taps. On the
     * worker thread, with the unlocked [knurd]. A server that doesn't take signed taps yet answers
     * 404, and taps keep opening in the browser.
     */
    private fun sendTapKeys(knurd: KnurdClient) {
        try {
            val here = knurd.get("/v1/tap-keys")
            if (here.code != 200) {
                prefs.edit().remove("tapRoute").apply()
                return
            }
            var answer = here.json
            if (!tapKeys.has() || !answer.optBoolean("everyday")) {
                if (!tapKeys.has()) tapKeys.create()
                val body = JSONObject().put("everyday", tapKeys.publicKey(SignedTap.EVERYDAY))
                tapKeys.publicKey(SignedTap.CONFIRM)?.let { body.put("confirm", it) }
                val sent = knurd.post("/v1/tap-keys", body)
                if (sent.code != 200) return
                answer = sent.json
            }
            prefs.edit().putString("tapRoute", SignedTap.Route.fromJson(answer).toJson().toString()).apply()
        } catch (e: Exception) {
            // Signed taps wait for the next refresh; nothing else depends on them.
        }
    }

    /** The link of the tag that opened the app, if one did. */
    private fun tagLinkFrom(intent: Intent?): String? {
        val data = intent?.data
        if (intent?.action == Intent.ACTION_VIEW && data?.scheme == "knura") {
            // The browser's "Open in Knura" button, on a tag that only works for paired phones.
            handoff(data.toString())
            return null
        }
        if (intent?.action != NfcAdapter.ACTION_NDEF_DISCOVERED) return null
        return TagLink.fromIntent(intent)
    }

    /**
     * Signs and sends a tap the browser handed over, once the person says so; never sends it back
     * to the browser. Any web page or message can open a knura://tap link, so the app asks first:
     * a link someone else read off a tag must not run its action as this phone without you knowing.
     */
    private fun handoff(uri: String) {
        val route = tapRoute()
        val link = route?.let { SignedTap.handoffLink(uri, it) }
        if (!vault.isPaired() || route == null || link == null || SignedTap.target(link, route) == null) {
            showHome("This phone isn't paired with the server this tag belongs to.", bad = true)
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Send this tap?")
            .setMessage("Only send it if you just tapped one of your tags and the browser opened. "
                + "If a web page or a message sent you here, cancel: someone may be trying to use your tag.")
            .setPositiveButton("Send") { _, _ ->
                if (!sendSignedTap(link, launched = true)) {
                    showHome("This phone isn't paired with the server this tag belongs to.", bad = true)
                }
            }
            .setNegativeButton(R.string.cancel) { _, _ -> showHome("Tap not sent.") }
            .setCancelable(false)
            .show()
    }

    /**
     * A tag opened the app. One of this server's tags is sent signed; anyone else's opens in the
     * browser, as it would without the app.
     */
    private fun onTagLink(link: String, launched: Boolean) {
        if (vault.isPaired() && sendSignedTap(link, launched)) return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)).addCategory(Intent.CATEGORY_BROWSABLE))
        } catch (e: android.content.ActivityNotFoundException) {
            showHome("No browser to open this tag's link.", bad = true)
            return
        }
        if (launched && !vault.isPaired()) finish()
    }

    /** Sends [link] signed with the everyday key, if it is one of this server's tags. */
    private fun sendSignedTap(link: String, launched: Boolean): Boolean {
        val route = tapRoute() ?: return false
        val target = SignedTap.target(link, route) ?: return false
        ui {
            notice = "Sending the tap…"
            noticeBad = false
            if (screen in TABS) render()
        }
        worker.execute {
            val result = try {
                val now = System.currentTimeMillis() / 1000
                val signature = tapKeys.signEveryday(SignedTap.message(target.query, route.phone, now, SignedTap.EVERYDAY))
                val reply = SignedTap.send(target.url, SignedTap.body(target.query, route.phone, now, SignedTap.EVERYDAY, signature))
                SignedTap.describe(reply.first, reply.second)
            } catch (e: IOException) {
                TagResults.Result(false, "Couldn't reach your server", explain(e, target.url), emptyList())
            } catch (e: Exception) {
                TagResults.Result(false, "Couldn't sign the tap", e.message ?: "The phone's tap key didn't work. Pair again.", emptyList())
            }
            ui {
                notice = null
                showResult("Tap", result, "", again = null)
                // Opened by the tap: get out of the way again after a moment.
                if (launched && result.good) root.postDelayed({ if (screen == Screen.RESULT) finish() }, 2500)
            }
        }
        return true
    }

    private fun fail(a: Action, why: String, lines: StringBuilder) = ui {
        val card = claim
        stop()
        if (a == Action.CLAIM && card != null && card.pack) {
            // Keep a pack card through a failed tag too: "Try again" goes on with the same card.
            packCard = card
        }
        showResult(if (packCard != null) packLabel() else a.label,
            TagResults.Result(false, "Didn't work", why, emptyList()), lines.toString(), getString(R.string.try_again))
    }

    /** The result screen's heading while claiming the tags of a pack card. */
    private fun packLabel() = resources.getQuantityString(R.plurals.claim_pack_count, packClaimed, packClaimed)

    private fun forgetPackCard() {
        packCard = null
        packClaimed = 0
    }

    private fun collect(into: StringBuilder, lines: JSONArray?) {
        if (lines == null) return
        for (i in 0 until lines.length()) {
            into.append(lines.getString(i)).append('\n')
        }
    }

    private fun ui(block: () -> Unit) = runOnUiThread(block)

    private companion object {
        val TABS = setOf(Screen.HOME, Screen.TAGS, Screen.TAPS, Screen.SERVER)

        /** A tap's time on its detail sheet, like "Dec 3, 9:41 PM". */
        val WHEN: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.US)
    }
}
