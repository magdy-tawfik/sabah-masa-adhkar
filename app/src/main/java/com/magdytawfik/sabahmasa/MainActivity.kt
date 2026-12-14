package com.magdytawfik.sabahmasa

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private val uiFont = FontFamily(Font(R.font.noto_arabic, FontWeight.Normal))
private val readingFont = FontFamily(Font(R.font.amiri))
private val quranFont = FontFamily(Font(R.font.amiri_quran))
private val corners = RoundedCornerShape(16.dp)
private val tagCorners = RoundedCornerShape(8.dp)
private val arabic = Locale.forLanguageTag("ar-EG")
internal fun ar(v: Int) = v.toString().map { if(it in '0'..'9') '٠'+(it-'0') else it }.joinToString("")
private fun clockText(min: Int) = "${ar(min/60).padStart(2,'٠')}:${ar(min%60).padStart(2,'٠')}"

private fun activeWindow(now: ZonedDateTime): Group? {
    val p = cairoPrayers(now.toLocalDate(), now.zone) ?: return null
    val i = now.toInstant()
    return when { p.fajr != null && p.dhuhr != null && !i.isBefore(p.fajr.toInstant()) && i.isBefore(p.dhuhr.toInstant()) -> Group.MORNING
        p.asr != null && p.isha != null && !i.isBefore(p.asr.toInstant()) && i.isBefore(p.isha.toInstant()) -> Group.EVENING
        else -> null }
}

@AndroidEntryPoint class MainActivity: ComponentActivity() {
    private val vm by viewModels<SabahViewModel>()
    private val pending = MutableStateFlow<Group?>(null)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accept(intent)
        setContent { Sabah(vm,pending,savedInstanceState==null) { pending.value = null } }
    }
    override fun onResume() { super.onResume(); vm.refresh() }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); accept(intent) }
    private fun accept(i: Intent?) { pending.value = Group.parse(i?.getStringExtra(GROUP_KEY)); i?.removeExtra(GROUP_KEY) }
    fun bars(isDark: Boolean) {
        val style = if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT) else SystemBarStyle.light(android.graphics.Color.TRANSPARENT,android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle=style, navigationBarStyle=style)
    }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable private fun Sabah(vm: SabahViewModel, pending: MutableStateFlow<Group?>, coldStart:Boolean, consumed: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val rows by vm.rows.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val minute by vm.minute.collectAsStateWithLifecycle()
    val open by pending.collectAsStateWithLifecycle()
    val c = LocalContext.current as MainActivity
    val nav=rememberNavController()
    val systemDark=isSystemInDarkTheme()
    val solarDark=remember(minute){afterSunset(ZonedDateTime.now())}
    val darkMode=when(settings.theme){ "light"->false; "dark"->true; "sunset"->solarDark ?: systemDark; else->systemDark }
    SideEffect { c.bars(darkMode) }
    var resumeChecked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(open,rows.isNotEmpty()) {
        if(rows.isNotEmpty()) {
            val target=open ?: if(coldStart && !resumeChecked) vm.previousGroup() else null
            resumeChecked=true
            target?.let { vm.rememberSession(it); nav.navigate(it.key) { popUpTo("home"); launchSingleTop=true }; consumed() }
        }
    }
    val scheme = if(settings.dynamicColor && Build.VERSION.SDK_INT>=31) { if(darkMode) dynamicDarkColorScheme(c) else dynamicLightColorScheme(c) } else if(darkMode) paperDark else paperLight
    val typography = Typography().let {
        val headline=it.headlineLarge.copy(fontFamily=uiFont,fontSize=24.sp,lineHeight=34.sp,fontWeight=FontWeight.SemiBold)
        val title=it.titleLarge.copy(fontFamily=uiFont,fontSize=18.sp,lineHeight=28.sp,fontWeight=FontWeight.Medium)
        val body=it.bodyLarge.copy(fontFamily=uiFont,fontSize=16.sp,lineHeight=26.sp,fontWeight=FontWeight.Normal)
        val label=it.labelLarge.copy(fontFamily=uiFont,fontSize=14.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium)
        val caption=it.bodySmall.copy(fontFamily=uiFont,fontSize=12.sp,lineHeight=18.sp,fontWeight=FontWeight.Normal)
        it.copy(headlineLarge=headline,headlineMedium=headline,titleLarge=title,titleMedium=title,bodyLarge=body,bodyMedium=body,bodySmall=caption,labelLarge=label,labelMedium=label,labelSmall=caption)

    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme=scheme,typography=typography,shapes=Shapes(extraSmall=corners,small=corners,medium=corners,large=corners,extraLarge=corners)) {
            Surface(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.safeDrawing).semantics{testTagsAsResourceId=true}) {
                    if (error) Text("تعذّر تحميل الأذكار. حاول فتح التطبيق من جديد.",Modifier.align(Alignment.Center).padding(24.dp))
                    else if(rows.isEmpty()) CircularProgressIndicator(Modifier.align(Alignment.Center).size(34.dp))
                    else NavHost(nav, startDestination="home") {
                        composable("home") { Home(rows,remember(minute){activeWindow(ZonedDateTime.now())},{ nav.navigate("settings") },{ nav.navigate("history") },{ vm.rememberSession(it); nav.navigate(it.key) }) }
                        composable("history") { val history by vm.history.collectAsStateWithLifecycle(); HistoryCalendar(history){ nav.popBackStack() } }
                        composable("settings") { Prefs(settings,vm,{ nav.popBackStack() }) }
                        Group.entries.forEach { group -> composable(group.key) {
                            Session(group,rows.filter { it.dhikr.category == group.key },settings,vm,
                                back={ vm.rememberSession(null); nav.popBackStack() },home={ vm.rememberSession(null); nav.popBackStack("home",false) })
                        } }
                    }
                }
            }
        }
    }
}

@Composable private fun Home(rows:List<Item>,highlight:Group?,prefs:()->Unit,history:()->Unit,open:(Group)->Unit) {
    val cs=MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().testTag("home-scroll").verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=16.dp),verticalArrangement=Arrangement.spacedBy(32.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Text("الوِرْدُ اليَوْمِيّ",style=MaterialTheme.typography.titleMedium,color=cs.primary)
            OutlinedButton(prefs,Modifier.testTag("settings")) { Text("الإعدادات") }
        }
        val evening=highlight==Group.EVENING
        val dawnInk=if(evening) cs.onSecondaryContainer else cs.onPrimaryContainer
        val dawnLight=if(evening) cs.secondaryContainer else cs.primaryContainer
        Surface(color=cs.surface,shape=corners,modifier=Modifier.fillMaxWidth()) {
            Column(Modifier.background(Brush.verticalGradient(listOf(dawnLight,cs.surfaceContainerLow))).padding(horizontal=24.dp,vertical=24.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE، d MMMM",arabic).withDecimalStyle(java.time.format.DecimalStyle.of(arabic))),color=dawnInk,style=MaterialTheme.typography.bodyMedium)
                Text("أذكار الصباح\nوالمساء",style=MaterialTheme.typography.headlineLarge,color=dawnInk)
                Text("وردك اليومي، خطوة بخطوة",style=MaterialTheme.typography.bodyMedium,color=cs.onPrimaryContainer)
            }
        }
        Text("اختر وردك",style=MaterialTheme.typography.titleLarge)
        Group.entries.forEach { group ->
            val list=rows.filter { it.dhikr.category==group.key }; val done=list.count { it.remaining==0 }
            val selected=highlight==group
            OutlinedCard(onClick={open(group)},modifier=Modifier.fillMaxWidth().testTag(group.key),shape=corners,
                colors=CardDefaults.outlinedCardColors(containerColor=if(selected) cs.surfaceVariant else cs.surface),
                border=androidx.compose.foundation.BorderStroke(1.dp,if(selected) cs.primary else cs.outlineVariant)) {
                Column(Modifier.padding(24.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(group.title,style=MaterialTheme.typography.titleLarge)
                            Text(if(done==list.size&&list.isNotEmpty()) "اكتمل ورد اليوم" else if(selected) "الوقت المناسب الآن" else "${ar(list.size)} ذكرًا",style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
                        }
                        Text("‹",fontSize=28.sp,color=cs.primary)
                    }
                    OliveProgress(done,list.size,Modifier.fillMaxWidth())
                }
            }
        }
        OutlinedButton(history,Modifier.fillMaxWidth().testTag("history")){Text("أثر الأيام")}
    }
}

@Composable private fun Header(title:String,back:()->Unit,action:@Composable (() -> Unit)?=null) {
    Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(2.dp)) {
        TextButton(back,Modifier.testTag("back")) { Text("رجوع") }
        Text(title,Modifier.weight(1f),style=MaterialTheme.typography.titleMedium,textAlign=TextAlign.Center)
        if(action!=null) action() else Spacer(Modifier.width(65.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Session(group:Group, list:List<Item>, settings:UserSettings, vm:SabahViewModel, back:()->Unit, home:()->Unit) {
    val cs=MaterialTheme.colorScheme
    val state=rememberLazyListState()
    val active=list.indexOfFirst { it.remaining>0 }
    val completed=list.isNotEmpty()&&active<0
    var lastTap by remember(group,active) { mutableLongStateOf(0) }
    var fastRun by remember(group,active) { mutableIntStateOf(0) }
    var pulses by remember(group,active) { mutableIntStateOf(0) }
    var slowed by remember(group,active) { mutableStateOf(false) }
    var lastPulse by remember(group,active) { mutableLongStateOf(0) }
    val tapItem:(Item)->Unit = { item ->
        val now=android.os.SystemClock.elapsedRealtime()
        if(item.dhikr.id==list.getOrNull(active)?.dhikr?.id) {
            fastRun=nextFastRun(fastRun,now-lastTap)
            lastTap=now
            val slow=fastRun>=2
            if(!slow || !slowed || now-lastPulse>=800) {
                slowed=slow
                pulses++
                lastPulse=now
            }
        }
        vm.tap(item)
    }
    var review by rememberSaveable { mutableStateOf(false) }
    var reset by rememberSaveable { mutableStateOf(false) }
    var manualOpen by rememberSaveable { mutableStateOf<String?>(null) }
    var virtueId by rememberSaveable { mutableStateOf<String?>(null) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(active,review) {
        if (!completed && active >= 0 && !review) {
            if(first) state.scrollToItem(active) else state.animateScrollToItem(active)
            first=false
        }
        vm.scheduler.clearNotification(group)
    }
    BackHandler { if(review && completed) review=false else back() }
    Column(Modifier.fillMaxSize()) {
        Header(group.title,back) { TextButton({reset=true},Modifier.testTag("reset")) { Text("إعادة الضبط") } }
        val done=list.count { it.remaining==0 }
        if(completed && !review) {
          CycleStillness(true) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(15.dp,Alignment.CenterVertically),horizontalAlignment=Alignment.CenterHorizontally){
                Text("تقبَّل الله منك",fontFamily=readingFont,fontSize=32.sp,lineHeight=56.sp,textAlign=TextAlign.Center)
                OliveProgress(done,list.size,Modifier.width(140.dp))
                Button(home,Modifier.fillMaxWidth().testTag("home-return")) { Text("العودة إلى الرئيسية") }
                TextButton({review=true},Modifier.testTag("review")) { Text("مراجعة الأذكار") }
            }
          }
        } else {
          Box(Modifier.weight(1f).fillMaxWidth()) {
          LazyColumn(state=state,contentPadding=PaddingValues(20.dp,12.dp,20.dp,123.dp),verticalArrangement=Arrangement.spacedBy(16.dp),modifier=Modifier.fillMaxSize().testTag("session")) {
            itemsIndexed(list,key={_,i-> i.dhikr.id }) { index,item ->
                val current=index==active; val expanded=current||manualOpen==item.dhikr.id
                val ready = item.remaining>0
                val cardColor by animateColorAsState(if(current) cs.surface else cs.background,label="card")
                OutlinedCard(Modifier.fillMaxWidth(),colors=CardDefaults.outlinedCardColors(containerColor=cardColor),border=androidx.compose.foundation.BorderStroke(1.dp,cs.outlineVariant)) {
                    Column(Modifier.padding(24.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        if(expanded) {
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                Text("الذكر ${ar(index+1)}",style=MaterialTheme.typography.labelLarge,color=cs.primary)
                                if(current) Text("${ar(item.dhikr.repeat)} تكرار",style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
                                if(!current) TextButton({ manualOpen=null },Modifier.testTag("fold")) { Text("طيّ") }
                            }
                            if(current) OliveProgress(done,list.size,Modifier.fillMaxWidth())
                            val tap = { tapItem(item) }
                            if(ready) Surface(onClick=tap,modifier=Modifier.fillMaxWidth().semantics { role=Role.Button; stateDescription="المتبقي ${ar(item.remaining)}" }.testTag("dhikr-text"),color=Color.Transparent) {
                                ArabicDhikr(item.dhikr.text,settings.font)
                            } else ArabicDhikr(item.dhikr.text,settings.font)
                            if(item.dhikr.note.isNotEmpty()) Text(item.dhikr.note,style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
                            if(item.dhikr.virtue.isNotBlank()) OutlinedButton({virtueId=item.dhikr.id},Modifier.testTag("virtue")) { Text("عرض الفضل") }
                            if(ready && !current) OilCounter(item,tap,compact=true)
                            if(!ready) Text("تمّ",style=MaterialTheme.typography.labelLarge,color=cs.primary)
                        } else {
                            TextButton({manualOpen=item.dhikr.id},Modifier.fillMaxWidth().testTag("item-${item.dhikr.id}")) {
                                Text(item.dhikr.text.take(56).let { if(it.length<item.dhikr.text.length) "$it…" else it },Modifier.weight(1f),maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                Spacer(Modifier.width(6.dp)); if(!ready) Text("تمّ")
                            }
                        }
                    }
                }
            }
          }
          if(active>=0) Spacer(Modifier.align(Alignment.BottomCenter).zIndex(1f).fillMaxWidth().height(22.dp).background(Brush.verticalGradient(listOf(Color.Transparent,cs.background))))
          }
          list.getOrNull(active)?.let { running ->
            Surface(color=cs.background,shadowElevation=0.dp) {
              Box(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=9.dp)) { OilCounter(running,{tapItem(running)},sessionPulse=pulses,slow=slowed) }
            }
          }
        }
    }
    if(reset) AlertDialog(onDismissRequest={reset=false},title={Text("إعادة ضبط ورد ${group.arabic}؟")},text={Text("سيبدأ هذا الورد من جديد اليوم فقط.")},confirmButton={TextButton({vm.reset(group); reset=false; review=false; manualOpen=null},Modifier.testTag("confirm-reset")){Text("إعادة الضبط")}},dismissButton={TextButton({reset=false},Modifier.testTag("cancel-reset")){Text("إلغاء")}})
    list.firstOrNull { it.dhikr.id==virtueId && it.dhikr.virtue.isNotBlank() }?.let { item -> ModalBottomSheet(onDismissRequest={virtueId=null},containerColor=cs.surface,contentColor=cs.onSurface,shape=RoundedCornerShape(topStart=24.dp,topEnd=24.dp)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=24.dp).padding(bottom=28.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("الفضل",style=MaterialTheme.typography.titleLarge)
            Text(item.dhikr.virtue,style=MaterialTheme.typography.bodyLarge)
            FilledTonalButton({virtueId=null},Modifier.fillMaxWidth().testTag("close-virtue")){Text("إغلاق")}
        }
    } }
}

private val verseBlocks = Regex("﴿([^﴿﴾]+)﴾")

@Composable private fun ArabicDhikr(text:String,scale:Float) {
    val matches=remember(text){verseBlocks.findAll(text).toList()}
    if(matches.isEmpty()) {
        ReadingParagraph(text,scale,false)
    } else Column(Modifier.fillMaxWidth().padding(vertical=3.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        var start=0
        matches.forEach { match ->
            val intro=text.substring(start,match.range.first).trim()
            if(intro.isNotEmpty()) ReadingParagraph(intro,scale,false,24)
            // Keep the original brackets in the reviewed source. Set each verse on its own
            // RTL block, so an opening bracket never floats beside the preceding invocation.
            ReadingParagraph(match.groupValues[1].trim().replace(Regex("\\s*[۞*]\\s*"), "\n"),scale,true)
            start=match.range.last+1
        }
    }
}

@Composable private fun ReadingParagraph(text:String, scale:Float, quran:Boolean, base:Int=24) {
    val style=MaterialTheme.typography.bodyLarge.copy(
        fontFamily=if(quran) quranFont else readingFont,
        fontSize=(base*scale).sp,lineHeight=(46*scale).sp,
        color=MaterialTheme.colorScheme.onSurface, textAlign=TextAlign.Right, textDirection=TextDirection.Rtl,
        lineBreak=LineBreak.Simple, hyphens=Hyphens.None,
        platformStyle=PlatformTextStyle(includeFontPadding=true)
    )
    Text(text,Modifier.fillMaxWidth(),style=style)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Prefs(settings:UserSettings,vm:SabahViewModel,back:()->Unit) {
    val cs=MaterialTheme.colorScheme
    val context=LocalContext.current
    var permissionsDenied by rememberSaveable { mutableStateOf(false) }
    var pendingGroup by rememberSaveable { mutableStateOf<Group?>(null) }
    var pick by rememberSaveable { mutableStateOf<Group?>(null) }
    var fontPreview by remember(settings.font) { mutableFloatStateOf(settings.font) }
    var canExact by remember { mutableStateOf(vm.scheduler.canExact()) }
    val allow=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pendingGroup?.let{ if(granted) vm.reminder(it,enabled=true) else permissionsDenied=true }
        pendingGroup=null
    }
    val exactAccess=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        canExact=vm.scheduler.canExact()
        if(canExact) vm.exact(true)
    }
    Column(Modifier.fillMaxSize()) {
        Header("الإعدادات",back)
        Column(Modifier.fillMaxSize().testTag("settings-scroll").verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(15.dp)) {
            SettingSection("القراءة") {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                    Text("حجم خط الذكر",style=MaterialTheme.typography.bodyLarge)
                    Text("${ar(kotlin.math.round(fontPreview*24).toInt())}",color=cs.primary)
                }
                Slider(fontPreview,{fontPreview=it},onValueChangeFinished={vm.font(fontPreview)},valueRange=(20f/24f)..(34f/24f), steps=13,
                    colors=SliderDefaults.colors(thumbColor=cs.primary,activeTrackColor=cs.primary,inactiveTrackColor=cs.surfaceVariant,activeTickColor=cs.onPrimary,inactiveTickColor=cs.onSurfaceVariant),
                    modifier=Modifier.testTag("font-size").semantics{contentDescription="حجم خط الذكر"})
                Surface(color=cs.surfaceVariant,shape=corners,modifier=Modifier.fillMaxWidth()) {
                    Box(Modifier.padding(horizontal=12.dp,vertical=5.dp)) { ArabicDhikr("معاينة حجم خط الذكر",fontPreview) }
                }
                HorizontalDivider(Modifier.padding(vertical=6.dp),color=cs.outlineVariant)
                ToggleRow("اهتزاز عند العدّ",settings.haptic,"haptics",vm::haptic)
            }
            SettingSection("المظهر") {
                val options=listOf("system" to "حسب النظام","light" to "فاتح","dark" to "داكن")
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    options.forEach { (key,label) ->
                        FilterChip(settings.theme==key,{vm.theme(key)},{Text(label,textAlign=TextAlign.Center)},modifier=Modifier.weight(1f).testTag("theme-$key"),shape=tagCorners,colors=FilterChipDefaults.filterChipColors(selectedContainerColor=cs.primaryContainer,selectedLabelColor=cs.onPrimaryContainer))
                    }
                }
                if(ZoneId.systemDefault().id=="Africa/Cairo") FilterChip(settings.theme=="sunset",{vm.theme(if(settings.theme=="sunset") "system" else "sunset")},{Text("داكن بعد الغروب (القاهرة)")},modifier=Modifier.fillMaxWidth().testTag("theme-sunset"),shape=tagCorners)
                if(Build.VERSION.SDK_INT>=31) ToggleRow("ألوان خلفية الهاتف",settings.dynamicColor,"dynamic-color",vm::dynamicColor)
            }
            SettingSection("التذكيرات") {
                Group.entries.forEach { group ->
                    val reminder=settings.reminder(group)
                    ToggleRow("تذكير ${group.arabic}",reminder.enabled,"toggle-${group.key}") { value ->
                        if(value && Build.VERSION.SDK_INT>=33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) {
                            pendingGroup=group; allow.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else vm.reminder(group,enabled=value)
                    }
                    if(reminder.enabled) {
                        Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
                            FilterChip(reminder.kind=="habit",{vm.reminder(group,kind=if(reminder.kind=="habit") "clock" else "habit")},{Text("قبل موعدك المعتاد بـ١٠ دقائق")},modifier=Modifier.fillMaxWidth().testTag("habit-${group.key}"),shape=tagCorners)
                            if(ZoneId.systemDefault().id=="Africa/Cairo") FilterChip(reminder.kind=="prayer",{vm.reminder(group,kind=if(reminder.kind=="prayer") "clock" else "prayer")},{Text(if(group==Group.MORNING) "بعد الفجر بـ١٠ دقائق (القاهرة)" else "بعد العصر بـ١٠ دقائق (القاهرة)")},modifier=Modifier.fillMaxWidth().testTag("prayer-${group.key}"),shape=tagCorners)
                        }
                    }
                    OutlinedButton({pick=group},Modifier.fillMaxWidth().testTag("time-${group.key}")) { Text("${if(reminder.kind=="clock") "وقت" else "الوقت البديل لـ"} ${group.arabic}   ${clockText(reminder.minutes)}") }
                }
                HorizontalDivider(Modifier.padding(vertical=4.dp),color=cs.outlineVariant)
                ToggleRow("في الوقت بالضبط",settings.exact&&canExact,"exact") { value ->
                    if(value && !vm.scheduler.canExact() && Build.VERSION.SDK_INT>=31) {
                        exactAccess.launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:${context.packageName}")))
                    } else vm.exact(value)
                }
                Text("يحتاج التذكير حسب عادتك إلى ٣ أيام قراءة على الأقل خلال آخر ١٤ يومًا. تُحفظ الأوقات على هاتفك فقط.",style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
                Text("قد يتأخر التذكير العادي عند توفير البطارية. لو أتممت الورد، لن يصلك تذكيره في ذلك اليوم.",style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
    if(permissionsDenied) AlertDialog(onDismissRequest={permissionsDenied=false},title={Text("إذن الإشعارات")},text={Text("لم يتم تفعيل التذكير. يمكنك السماح بالإشعارات من إعدادات الهاتف ثم تفعيله هنا.")},confirmButton={TextButton({permissionsDenied=false}){Text("حسنًا")}})
    pick?.let { g ->
        val mins=settings.reminder(g).minutes
        key(g.key) {
            val state=rememberTimePickerState(mins/60,mins%60,is24Hour=true)
            AlertDialog(onDismissRequest={pick=null},title={Text("وقت ${g.arabic}")},text={Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){TimeInput(state)}},
                confirmButton={TextButton({vm.reminder(g,time=state.hour*60+state.minute);pick=null},Modifier.testTag("save-time")){Text("حفظ")}},
                dismissButton={TextButton({pick=null},Modifier.testTag("cancel-time")){Text("إلغاء")}})
        }
    }
}

@Composable private fun SettingSection(title:String, body:@Composable ColumnScope.()->Unit) {
    val cs=MaterialTheme.colorScheme
    OutlinedCard(Modifier.fillMaxWidth(),colors=CardDefaults.outlinedCardColors(containerColor=cs.surface),border=androidx.compose.foundation.BorderStroke(1.dp,cs.outlineVariant)) {
        Column(Modifier.padding(24.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Text(title,style=MaterialTheme.typography.titleLarge,color=cs.primary)
            body()
        }
    }
}

@Composable private fun ToggleRow(label:String,value:Boolean,tag:String,onChange:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=53.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
        Text(label,Modifier.weight(1f),style=MaterialTheme.typography.bodyLarge)
        val cs=MaterialTheme.colorScheme
        Switch(value,onChange,Modifier.testTag(tag).semantics{contentDescription=label},colors=SwitchDefaults.colors(checkedTrackColor=cs.primary,checkedThumbColor=cs.onPrimary,uncheckedThumbColor=cs.outline,uncheckedTrackColor=cs.surfaceVariant))
    }
}
