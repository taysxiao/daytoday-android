package dev.daytoday.android.ui

import dev.daytoday.android.engine.WeatherWords
import dev.daytoday.android.model.Weather
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

interface UiStrings {
    val code: String
    val locale: Locale

    val today: String
    val before: String
    val addToToday: String
    val addToTodayHint: String
    val pullDownForBefore: String
    val morningQuestion: String
    val endingQuestion: String
    val oneLineAboutToday: String
    val tapToAddLine: String
    val allDoneRest: String
    val inlineAddOne: String
    val inlineAddAnother: String
    val writtenMeta: (time: String, done: Int, total: Int) -> String
    val settledMeta: (written: String, settled: String) -> String
    val weatherName: (Weather) -> String
    val weatherMeaning: (Weather) -> String
    val dateLine: (LocalDate) -> String
    val detailDate: (LocalDate) -> String
    val monthHeading: (LocalDate) -> String
    val shortDate: (LocalDate) -> String

    val carryTitle: String
    val carryBody: String
    val bringToToday: String
    val letGo: String
    val didIt: String
    val yesterdayOpenHint: String
    val addLookBack: String
    val lookBackTitle: String
    val shareExport: String
    val shareExportBody: String
    val shareToday: String

    val beforeHeadline: String
    val beforeBody: String
    val monthSoFar: (Int) -> String
    val monthWritten: (Int, String) -> String
    val stopsAtToday: String
    val emptyHistory: String
    val blankDay: String
    val todayCell: String
    val writtenLegend: String

    val composerTitle: String
    val kindIntention: String
    val kindRemember: String
    val kindAlso: String
    val composerPlaceholder: String
    val timeLabel: String
    val addTime: String
    val clear: String
    val glyphLabel: String
    val addButton: String
    val editTitle: String
    val saveChanges: String
    val delete: String
    val cancel: String
    val save: String
    val ok: String
    val close: String
    val voiceUnavailable: String
    val voiceAdded: (Int) -> String
    val composeEmpty: String

    val settingsTitle: String
    val settingsSubtitle: String
    val appearance: String
    val appearanceAuto: String
    val appearanceLight: String
    val appearanceDark: String
    val haptics: String
    val hapticsDetail: String
    val nudges: String
    val nudgesDetail: String
    val morningReminder: String
    val eveningReminder: String
    val eveningWords: String
    val eveningWordsHint: String
    val languageLabel: String
    val languageSystem: String
    val languageEnglish: String
    val languageChinese: String
    val languageJapanese: String
    val timeBoundaries: String
    val dayStartsAt: String
    val eveningStartsAt: String
    val lightStartsAt: String
    val darkStartsAt: String
    val taskReminderLead: String
    val minutesBefore: (Int) -> String
    val appLock: String
    val lockSection: String
    val appLockDetail: String
    val lockUnavailable: String
    val lockedTitle: String
    val lockedSubtitle: String
    val unlock: String
    val unlockPromptTitle: String
    val unlocking: String
    val supporterPackTitle: String
    val supporterPackSummary: String
    val supporterPackSheetBody: String
    val appIconTitle: String
    val appIconDetail: String
    val iconOriginal: String
    val iconChanged: String
    val dataTitle: String
    val exportJson: String
    val exportMarkdown: String
    val importBackup: String
    val loadSample: String
    val clearAll: String
    val clearConfirmTitle: String
    val clearConfirmBody: String
    val loadSampleConfirmBody: String
    val notificationsBlocked: String
    val aboutTitle: String
    val aboutBody: String
    val sourceAndIssues: String
    val unofficialNote: String

    val imported: (Int) -> String
    val importFailed: String
    val exportFailed: String
    val sampleLoaded: String
    val daysCleared: String
}

private fun pattern(pattern: String, locale: Locale): DateTimeFormatter =
    DateTimeFormatter.ofPattern(pattern, locale)

object StringsEn : UiStrings {
    override val code = "en"
    override val locale: Locale = Locale.ENGLISH
    private val dateLineFmt = pattern("EEEE, MMMM d", locale)
    private val detailDateFmt = pattern("EEEE, d MMMM", locale)
    private val monthFmt = pattern("MMMM yyyy", locale)
    private val shortFmt = pattern("MMM d", locale)

    override val today = "Today"
    override val before = "Before"
    override val addToToday = "Add to today"
    override val addToTodayHint = "Add to today. Long press to speak."
    override val pullDownForBefore = "Pull down for the days before"
    override val morningQuestion = "How did you wake up?"
    override val endingQuestion = "How did today end?"
    override val oneLineAboutToday = "Add a note about today…"
    override val tapToAddLine = "Tap to add a line"
    override val allDoneRest = "All done. The rest of today is yours."
    override val inlineAddOne = "a thing"
    override val inlineAddAnother = "one more"
    override val writtenMeta: (String, Int, Int) -> String = { time, done, total ->
        val tail = if (total > 0) " · $done of $total done" else ""
        "Written $time$tail"
    }
    override val settledMeta: (String, String) -> String = { written, settled ->
        "Written $written · settled at $settled"
    }
    override val weatherName: (Weather) -> String = { WeatherWords.word(it, "en") }
    override val weatherMeaning: (Weather) -> String = { WeatherWords.meaning(it, "en") }
    override val dateLine: (LocalDate) -> String = { it.format(dateLineFmt) }
    override val detailDate: (LocalDate) -> String = { it.format(detailDateFmt) }
    override val monthHeading: (LocalDate) -> String = { it.format(monthFmt) }
    override val shortDate: (LocalDate) -> String = { it.format(shortFmt) }

    override val carryTitle = "Still open from yesterday"
    override val carryBody = "Bring it into today, let it go, or tick it off if you did it after all."
    override val bringToToday = "Bring to today"
    override val letGo = "Let it go"
    override val didIt = "I did it"
    override val yesterdayOpenHint = "Yesterday is still open today. Tap a thing or edit a typo."
    override val addLookBack = "Add a look-back"
    override val lookBackTitle = "A dated look-back"
    override val shareExport = "Share & export"
    override val shareExportBody = "Share today’s sentence, or take all your days with you."
    override val shareToday = "Share today’s sentence"

    override val beforeHeadline = "Each day settles into a small sky."
    override val beforeBody = "Your calendar is made of them, in the colours of how you woke up and how the day ended. Choose one to read it again. It stops at today, because tomorrow isn’t written yet."
    override val monthSoFar: (Int) -> String = { n -> "$n ${if (n == 1) "day" else "days"} so far" }
    override val monthWritten: (Int, String) -> String = { n, w ->
        "$n days written" + if (w.isNotBlank()) " · mostly $w" else ""
    }
    override val stopsAtToday = "The calendar stops at today."
    override val emptyHistory = "Nothing before yet. The days you write will settle here as small skies."
    override val blankDay = "no sentence"
    override val todayCell = "today"
    override val writtenLegend = "Written"

    override val composerTitle = "What do you mean to do?"
    override val kindIntention = "Hoping to"
    override val kindRemember = "Don’t forget"
    override val kindAlso = "Also,"
    override val composerPlaceholder = "e.g. call Mom"
    override val timeLabel = "Time"
    override val addTime = "Add a time"
    override val clear = "Clear"
    override val glyphLabel = "Little picture"
    override val addButton = "Add to today"
    override val editTitle = "Edit this thing"
    override val saveChanges = "Save changes"
    override val delete = "Delete"
    override val cancel = "Cancel"
    override val save = "Save"
    override val ok = "OK"
    override val close = "Close"
    override val voiceUnavailable = "Speech recognition isn’t available here. You can type instead."
    override val voiceAdded: (Int) -> String = { n -> "$n ${if (n == 1) "thing" else "things"} added" }
    override val composeEmpty = "Write something first."

    override val settingsTitle = "Quiet settings"
    override val settingsSubtitle = "Everything stays on this phone. No account, no analytics."
    override val appearance = "Appearance"
    override val appearanceAuto = "Auto (day / night)"
    override val appearanceLight = "Light"
    override val appearanceDark = "Ink-dark"
    override val haptics = "Gentle haptics"
    override val hapticsDetail = "A small tap when a thing is done or the weather changes."
    override val nudges = "Gentle nudges"
    override val nudgesDetail = "At most two a day. They stop on their own if you let them pass."
    override val morningReminder = "Morning nudge"
    override val eveningReminder = "Evening nudge"
    override val eveningWords = "Evening words"
    override val eveningWordsHint = "Now write it down, in your own words."
    override val languageLabel = "Language"
    override val languageSystem = "System"
    override val languageEnglish = "English"
    override val languageChinese = "简体中文"
    override val languageJapanese = "日本語"
    override val dataTitle = "Your days"
    override val exportJson = "Export JSON"
    override val exportMarkdown = "Export Markdown"
    override val importBackup = "Import Android JSON backup"
    override val loadSample = "Load sample days"
    override val clearAll = "Clear all days"
    override val clearConfirmTitle = "Clear every day?"
    override val clearConfirmBody = "This removes all days, reflections and look-backs from this phone. Export a backup first if you may want them again."
    override val loadSampleConfirmBody = "This replaces the days currently on this phone with a set of sample days, including a sample Today. Export a backup first if you want to keep your days."
    override val notificationsBlocked = "Notifications are off in system settings, so nudges cannot appear."
    override val aboutTitle = "About this adaptation"
    override val aboutBody = "An unofficial, clean-room Android adaptation of Day to Day: To do, and done (iOS 1.0.1). Local-first, with no account and no analytics. Not affiliated with the original designer."
    override val sourceAndIssues = "Source & issues"
    override val unofficialNote = "UNOFFICIAL ANDROID PORT"
    override val timeBoundaries = "Day & light"
    override val dayStartsAt = "Day starts at"
    override val eveningStartsAt = "Evening starts at"
    override val lightStartsAt = "Light starts at"
    override val darkStartsAt = "Ink-dark starts at"
    override val taskReminderLead = "Timed things"
    override val minutesBefore: (Int) -> String = { m -> "$m minutes before" }
    override val appLock = "Lock with Face ID"
    override val lockSection = "Lock"
    override val appLockDetail = "On Android this uses face, fingerprint, or your device lock. It locks when the app goes to the background."
    override val lockUnavailable = "Set a secure screen lock first, then turn this on."
    override val lockedTitle = "Your days are locked"
    override val lockedSubtitle = "Unlock to see today and the days before."
    override val unlock = "Unlock"
    override val unlockPromptTitle = "Unlock Day to Day"
    override val unlocking = "Checking…"
    override val supporterPackTitle = "Supporter Pack"
    override val supporterPackSummary = "Sky posters, palettes, sticker sets and app icons · US$9.99 one-time (original app)"
    override val supporterPackSheetBody = "The original iOS app offers a one-time US$9.99 Supporter Pack with sky posters, extra palettes, sticker sets and app icons. For this personal Android build, the eight alternate app icons were extracted from the IPA’s Assets.car and 48 colour stickers were rebuilt as vector drawables from the public art map. No payment or account is involved."
    override val appIconTitle = "App icon"
    override val appIconDetail = "Eight launcher icons recovered from the IPA. Tap one to switch this phone’s home-screen icon."
    override val iconOriginal = "Original"
    override val iconChanged = "App icon changed. Check your home screen."

    override val imported: (Int) -> String = { "Imported $it ${if (it == 1) "day" else "days"}." }
    override val importFailed = "That file isn’t a Day to Day Android backup."
    override val exportFailed = "Couldn’t write the file."
    override val sampleLoaded = "Sample days loaded."
    override val daysCleared = "All days cleared."
}

object StringsZh : UiStrings {
    override val code = "zh"
    override val locale: Locale = Locale.SIMPLIFIED_CHINESE
    private val dateLineFmt = pattern("M月d日 EEEE", locale)
    private val detailDateFmt = pattern("M月d日 EEEE", locale)
    private val monthFmt = pattern("yyyy年M月", locale)
    private val shortFmt = pattern("M月d日", locale)

    override val today = "今天"
    override val before = "从前"
    override val addToToday = "添加一件事"
    override val addToTodayHint = "添加一件事，长按说话"
    override val pullDownForBefore = "下拉，看看从前的日子"
    override val morningQuestion = "今天的心情，是什么天气？"
    override val endingQuestion = "最后是什么天气？"
    override val oneLineAboutToday = "写点什么…"
    override val tapToAddLine = "点一下，写一句"
    override val allDoneRest = "都做完了。今天剩下的时间，随你安排。"
    override val inlineAddOne = "一件事"
    override val inlineAddAnother = "再加一件"
    override val writtenMeta: (String, Int, Int) -> String = { time, done, total ->
        val tail = if (total > 0) " · $total 件中完成 $done 件" else ""
        "写于 $time$tail"
    }
    override val settledMeta: (String, String) -> String = { written, settled ->
        "写于 $written · $settled 落定"
    }
    override val weatherName: (Weather) -> String = { WeatherWords.word(it, "zh") }
    override val weatherMeaning: (Weather) -> String = { WeatherWords.meaning(it, "zh") }
    override val dateLine: (LocalDate) -> String = { it.format(dateLineFmt) }
    override val detailDate: (LocalDate) -> String = { it.format(detailDateFmt) }
    override val monthHeading: (LocalDate) -> String = { it.format(monthFmt) }
    override val shortDate: (LocalDate) -> String = { it.format(shortFmt) }

    override val carryTitle = "昨天还有没做完的"
    override val carryBody = "可以带到今天，轻轻放下，或者标记为其实已经做了。"
    override val bringToToday = "带到今天"
    override val letGo = "放下"
    override val didIt = "做了"
    override val yesterdayOpenHint = "昨天今天仍可修改：点一下完成，或改个错字。"
    override val addLookBack = "补一句回望"
    override val lookBackTitle = "写给那天的回望"
    override val shareExport = "分享与导出"
    override val shareExportBody = "把今天分享出去，或把全部日子带走备份。"
    override val shareToday = "分享今天的一句话"

    override val beforeHeadline = "每一天，都落成一小片天空。"
    override val beforeBody = "日历由这些小小的天空组成，颜色来自你醒来时和一天结束时的天气。点开一天，可以再读一遍。它只写到今天，因为明天还没有被写下。"
    override val monthSoFar: (Int) -> String = { n -> "这个月写了 $n 天" }
    override val monthWritten: (Int, String) -> String = { n, w ->
        "写了 $n 天" + if (w.isNotBlank()) " · 多为$w" else ""
    }
    override val stopsAtToday = "日历只写到今天。"
    override val emptyHistory = "还没有从前。你写下的日子，会在这里落成一小片天空。"
    override val blankDay = "空白"
    override val todayCell = "今天"
    override val writtenLegend = "写下的日子"

    override val composerTitle = "今天想做什么？"
    override val kindIntention = "还来得及"
    override val kindRemember = "别忘了"
    override val kindAlso = "另外，"
    override val composerPlaceholder = "例如：给妈妈打电话"
    override val timeLabel = "时间"
    override val addTime = "加个时间"
    override val clear = "清除"
    override val glyphLabel = "小图标"
    override val addButton = "完成"
    override val editTitle = "修改这件事"
    override val saveChanges = "保存修改"
    override val delete = "删除"
    override val cancel = "取消"
    override val save = "保存"
    override val ok = "好"
    override val close = "关闭"
    override val voiceUnavailable = "这台设备暂时没有语音识别，可以直接打字。"
    override val voiceAdded: (Int) -> String = { n -> "已加入 $n 件事" }
    override val composeEmpty = "先写点什么吧。"

    override val settingsTitle = "安静的设置"
    override val settingsSubtitle = "所有内容只留在这台手机里：没有账号，没有统计。"
    override val appearance = "外观"
    override val appearanceAuto = "自动（日 / 夜）"
    override val appearanceLight = "浅色"
    override val appearanceDark = "墨黑"
    override val haptics = "轻触反馈"
    override val hapticsDetail = "完成一件事或切换天气时，轻轻震一下。"
    override val nudges = "轻声提醒"
    override val nudgesDetail = "每天最多两次。错过就让它过去。"
    override val morningReminder = "早间提醒"
    override val eveningReminder = "晚间提醒"
    override val eveningWords = "晚间提醒的话"
    override val eveningWordsHint = "现在写下来，用你的原话。"
    override val languageLabel = "语言"
    override val languageSystem = "跟随系统"
    override val languageEnglish = "English"
    override val languageChinese = "简体中文"
    override val languageJapanese = "日本語"
    override val dataTitle = "你的日子"
    override val exportJson = "导出 JSON"
    override val exportMarkdown = "导出 Markdown"
    override val importBackup = "导入 Android JSON 备份"
    override val loadSample = "载入示例日子"
    override val clearAll = "清空所有日子"
    override val clearConfirmTitle = "清空所有日子？"
    override val clearConfirmBody = "这会删除本机上的全部日子、收尾句和回望。如果想保留，请先导出备份。"
    override val loadSampleConfirmBody = "这会用一组示例日子（包括一个示例“今天”）替换本机现有内容。想保留现有日子，请先导出备份。"
    override val notificationsBlocked = "系统设置里关闭了通知权限，所以提醒不会出现。"
    override val aboutTitle = "关于这个适配版"
    override val aboutBody = "这是 Day to Day: To do, and done（iOS 1.0.1）的非官方 Android 适配版，纯本地保存，没有账号，没有统计，与原设计者无隶属关系。"
    override val sourceAndIssues = "源码与问题反馈"
    override val unofficialNote = "非官方 ANDROID 适配版"
    override val timeBoundaries = "时间节点"
    override val dayStartsAt = "一天开始于"
    override val eveningStartsAt = "晚上开始于"
    override val lightStartsAt = "浅色从这时开始"
    override val darkStartsAt = "墨黑从这时开始"
    override val taskReminderLead = "有时间的事"
    override val minutesBefore: (Int) -> String = { m -> "提前 $m 分钟" }
    override val appLock = "用面容 ID 锁定"
    override val lockSection = "锁定"
    override val appLockDetail = "在 Android 上使用面容、指纹或设备锁屏密码；切到后台再回来时会自动上锁。"
    override val lockUnavailable = "请先在系统设置里设置锁屏密码或生物识别，再开启锁定。"
    override val lockedTitle = "你写下的日子已锁定"
    override val lockedSubtitle = "解锁后才能查看今天和从前的记录。"
    override val unlock = "解锁"
    override val unlockPromptTitle = "解锁 Day to Day"
    override val unlocking = "正在验证…"
    override val supporterPackTitle = "支持者包"
    override val supporterPackSummary = "天空海报、配色、贴纸组和 App 图标 · 原版 US$9.99 一次性买断"
    override val supporterPackSheetBody = "原版 iOS 应用提供一次性 US$9.99 的支持者包，包含天空海报、额外配色、贴纸组和 App 图标。这个自用 Android 版已从 IPA 的 Assets.car 解出 8 套备选图标，并把公开素材里的 48 个彩色贴纸重建为本地矢量资源，不需要付款或账号。"
    override val appIconTitle = "App 图标"
    override val appIconDetail = "从 IPA 解出的 8 套桌面图标，点一下即可换本机图标。"
    override val iconOriginal = "原版"
    override val iconChanged = "图标已切换，回桌面看看。"

    override val imported: (Int) -> String = { "已导入 $it 天。" }
    override val importFailed = "这个文件不是 Day to Day Android 的备份。"
    override val exportFailed = "写入文件失败。"
    override val sampleLoaded = "示例日子已载入。"
    override val daysCleared = "已清空所有日子。"
}

object StringsJa : UiStrings {
    override val code = "ja"
    override val locale: Locale = Locale.JAPANESE
    private val dateLineFmt = pattern("M月d日（E）", locale)
    private val detailDateFmt = pattern("M月d日（E）", locale)
    private val monthFmt = pattern("yyyy年M月", locale)
    private val shortFmt = pattern("M月d日", locale)

    override val today = "今日"
    override val before = "これまで"
    override val addToToday = "今日に追加"
    override val addToTodayHint = "今日に追加。長押しで音声入力"
    override val pullDownForBefore = "下に引いて、これまでの日々へ"
    override val morningQuestion = "今朝の気分は？"
    override val endingQuestion = "今日はどんな終わり方だった？"
    override val oneLineAboutToday = "今日のメモを書く…"
    override val tapToAddLine = "タップして一言"
    override val allDoneRest = "全部できた。あとは自分の時間。"
    override val inlineAddOne = "ひとつ"
    override val inlineAddAnother = "もうひとつ"
    override val writtenMeta: (String, Int, Int) -> String = { time, done, total ->
        val tail = if (total > 0) " · $done/$total 完了" else ""
        "記録 $time$tail"
    }
    override val settledMeta: (String, String) -> String = { written, settled ->
        "記録 $written · $settled に落ち着く"
    }
    override val weatherName: (Weather) -> String = { WeatherWords.word(it, "ja") }
    override val weatherMeaning: (Weather) -> String = { WeatherWords.meaning(it, "ja") }
    override val dateLine: (LocalDate) -> String = { it.format(dateLineFmt) }
    override val detailDate: (LocalDate) -> String = { it.format(detailDateFmt) }
    override val monthHeading: (LocalDate) -> String = { it.format(monthFmt) }
    override val shortDate: (LocalDate) -> String = { it.format(shortFmt) }

    override val carryTitle = "昨日のやり残し"
    override val carryBody = "今日に持ち越すか、手放すか、やったことにできます。"
    override val bringToToday = "今日に持ち越す"
    override val letGo = "手放す"
    override val didIt = "やった"
    override val yesterdayOpenHint = "昨日は今日中なら直せます。タップして完了、または誤字を直せます。"
    override val addLookBack = "あとから一言"
    override val lookBackTitle = "あとから見た感想"
    override val shareExport = "共有と書き出し"
    override val shareExportBody = "今日の一文を送るか、すべての日々をバックアップとして持ち出します。"
    override val shareToday = "今日の一文を共有"

    override val beforeHeadline = "一日一日が、小さな空になる。"
    override val beforeBody = "目が覚めたときと、一日の終わりの色で、カレンダーは小さな空でできています。開けば、もう一度読めます。明日はまだ書かれていないので、カレンダーは今日で止まります。"
    override val monthSoFar: (Int) -> String = { n -> "今月は $n 日" }
    override val monthWritten: (Int, String) -> String = { n, w ->
        "$n 日記録" + if (w.isNotBlank()) " · 多いのは$w" else ""
    }
    override val stopsAtToday = "カレンダーは今日で止まっています。"
    override val emptyHistory = "まだこれまでの日はありません。書いた日が、ここに小さな空として並びます。"
    override val blankDay = "文なし"
    override val todayCell = "今日"
    override val writtenLegend = "書いた日"

    override val composerTitle = "今日は何をする？"
    override val kindIntention = "したいこと"
    override val kindRemember = "忘れないこと"
    override val kindAlso = "なお、"
    override val composerPlaceholder = "例：ママに電話"
    override val timeLabel = "時刻"
    override val addTime = "時刻を追加"
    override val clear = "クリア"
    override val glyphLabel = "小さな絵"
    override val addButton = "今日に追加"
    override val editTitle = "このひとつを直す"
    override val saveChanges = "変更を保存"
    override val delete = "削除"
    override val cancel = "キャンセル"
    override val save = "保存"
    override val ok = "OK"
    override val close = "閉じる"
    override val voiceUnavailable = "この端末では音声認識を使えません。文字で入力してください。"
    override val voiceAdded: (Int) -> String = { n -> "$n 件追加しました" }
    override val composeEmpty = "まず何か書いてください。"

    override val settingsTitle = "静かな設定"
    override val settingsSubtitle = "すべてこの端末の中に。アカウントも解析もありません。"
    override val appearance = "外観"
    override val appearanceAuto = "自動（昼／夜）"
    override val appearanceLight = "ライト"
    override val appearanceDark = "インクのダーク"
    override val haptics = "やさしい振動"
    override val hapticsDetail = "完了したり天気を変えたりしたとき、小さく震えます。"
    override val nudges = "やさしいリマインダー"
    override val nudgesDetail = "1日最大2回。過ぎたら、それだけ。"
    override val morningReminder = "朝のリマインダー"
    override val eveningReminder = "夜のリマインダー"
    override val eveningWords = "夜のことば"
    override val eveningWordsHint = "今、自分の言葉で書いてみて。"
    override val languageLabel = "言語"
    override val languageSystem = "システム"
    override val languageEnglish = "English"
    override val languageChinese = "简体中文"
    override val languageJapanese = "日本語"
    override val dataTitle = "あなたの日々"
    override val exportJson = "JSON を書き出す"
    override val exportMarkdown = "Markdown を書き出す"
    override val importBackup = "Android JSON バックアップを読み込む"
    override val loadSample = "サンプルを読み込む"
    override val clearAll = "すべての日を消す"
    override val clearConfirmTitle = "すべての日を消しますか？"
    override val clearConfirmBody = "この端末の日々、振り返り、あとからの一言をすべて消します。残したい場合は先にバックアップを書き出してください。"
    override val loadSampleConfirmBody = "この端末の日々を、サンプルの今日を含む一連の日に置き換えます。残したい場合は先にバックアップを書き出してください。"
    override val notificationsBlocked = "通知がシステム設定でオフのため、リマインダーは表示されません。"
    override val aboutTitle = "このアダプテーションについて"
    override val aboutBody = "Day to Day: To do, and done（iOS 1.0.1）の非公式・クリーンルーム Android アダプテーション。端末内だけで動き、アカウントも解析もありません。原作者とは関係ありません。"
    override val sourceAndIssues = "ソースと不具合報告"
    override val unofficialNote = "非公式 ANDROID ポート"
    override val timeBoundaries = "一日の境目"
    override val dayStartsAt = "一日の始まり"
    override val eveningStartsAt = "夜の始まり"
    override val lightStartsAt = "ライト開始"
    override val darkStartsAt = "ダーク開始"
    override val taskReminderLead = "時刻のあること"
    override val minutesBefore: (Int) -> String = { m -> "$m 分前" }
    override val appLock = "Face ID でロック"
    override val lockSection = "ロック"
    override val appLockDetail = "Android では顔・指紋・端末の画面ロックを使います。バックグラウンドに回るとロックされます。"
    override val lockUnavailable = "先に端末の画面ロックか生体認証を設定してください。"
    override val lockedTitle = "あなたの日々はロックされています"
    override val lockedSubtitle = "ロックを解除すると、今日とこれまでの記録を読めます。"
    override val unlock = "ロック解除"
    override val unlockPromptTitle = "Day to Day のロックを解除"
    override val unlocking = "確認中…"
    override val supporterPackTitle = "サポーターパック"
    override val supporterPackSummary = "空のポスター、配色、ステッカー、アプリアイコン · 元アプリは US$9.99 の買い切り"
    override val supporterPackSheetBody = "元の iOS アプリには US$9.99 の買い切りサポーターパック（空のポスター、追加の配色、ステッカーセット、アプリアイコン）があります。この個人用 Android 版では IPA の Assets.car から 8 種類のアプリアイコンを取り出し、公開素材のカラーステッカー 48 個をローカルのベクター画像にしました。支払いもアカウントも不要です。"
    override val appIconTitle = "アプリアイコン"
    override val appIconDetail = "IPA から取り出した 8 種類のアイコンです。タップするとホーム画面のアイコンが変わります。"
    override val iconOriginal = "オリジナル"
    override val iconChanged = "アイコンを変更しました。ホーム画面をご確認ください。"

    override val imported: (Int) -> String = { "$it 日分を読み込みました。" }
    override val importFailed = "このファイルは Day to Day Android のバックアップではありません。"
    override val exportFailed = "ファイルを書き出せませんでした。"
    override val sampleLoaded = "サンプルを読み込みました。"
    override val daysCleared = "すべての日を消しました。"
}

fun resolveLanguage(setting: String, locale: Locale = Locale.getDefault()): String = when (setting) {
    "en", "zh", "ja" -> setting
    else -> when (locale.language) {
        "zh" -> "zh"
        "ja" -> "ja"
        else -> "en"
    }
}

fun stringsFor(code: String): UiStrings = when (code) {
    "zh" -> StringsZh
    "ja" -> StringsJa
    else -> StringsEn
}
