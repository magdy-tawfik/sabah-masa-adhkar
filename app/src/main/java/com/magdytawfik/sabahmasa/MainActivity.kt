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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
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
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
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
    if (now.zone.id != "Africa/Cairo") return null
    val p = PrayerTimes(Coordinates(30.0444,31.2357),DateComponents(now.year,now.monthValue,now.dayOfMonth),CalculationMethod.EGYPTIAN.parameters)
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
    val darkMode=when(settings.theme){ "light"->false; "dark"->true; else->isSystemInDarkTheme() }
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
    val roomy=LocalConfiguration.current.screenHeightDp>=610 && LocalConfiguration.current.fontScale<=1.15f
    val date=LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE، d MMMM",arabic).withDecimalStyle(java.time.format.DecimalStyle.of(arabic)))
    Column(Modifier.fillMaxSize().testTag("home-scroll").verticalScroll(rememberScrollState()).padding(horizontal=22.dp,vertical=8.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Text(date,style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
            TextButton(prefs,Modifier.testTag("settings")) { Text("الإعدادات") }
        }
        HorizontalDivider(color=cs.outline)
        Text("أذكار الصباح والمساء",Modifier.padding(top=if(roomy) 32.dp else 20.dp,bottom=9.dp),fontFamily=readingFont,fontSize=33.sp,lineHeight=47.sp,color=cs.onSurface)
        Text("اختر وردك",Modifier.padding(bottom=if(roomy) 18.dp else 12.dp),style=MaterialTheme.typography.bodyMedium,color=cs.onSurfaceVariant)
        Group.entries.forEach { group ->
            val list=rows.filter { it.dhikr.category==group.key }; val done=list.count { it.remaining==0 }
            val selected=highlight==group
            HorizontalDivider(color=cs.outlineVariant)
            Row(Modifier.fillMaxWidth().heightIn(min=if(roomy) 106.dp else 86.dp).clickable(role=Role.Button){open(group)}.testTag(group.key).padding(vertical=9.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(group.title,fontFamily=readingFont,fontSize=26.sp,lineHeight=37.sp,color=if(selected) cs.primary else cs.onSurface)
                    if(done==list.size&&list.isNotEmpty()) Text("اكتمل ورد اليوم",style=MaterialTheme.typography.bodySmall,color=cs.primary)
                    else if(selected) Text("الوقت المناسب الآن",style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
                    else Text("${ar(list.size)} ذكرًا",style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
                }
                Canvas(Modifier.size(15.dp)) {
                    val left=Offset(size.width*.34f,size.height*.5f)
                    drawLine(cs.primary,Offset(size.width*.67f,size.height*.22f),left,2.dp.toPx(),StrokeCap.Round)
                    drawLine(cs.primary,left,Offset(size.width*.67f,size.height*.78f),2.dp.toPx(),StrokeCap.Round)
                }
            }
        }
        HorizontalDivider(color=cs.outlineVariant)
        TextButton(history,Modifier.testTag("history").padding(top=if(roomy) 18.dp else 8.dp)){Text("أثر الأيام")}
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
    val tapItem:(Item)->Unit = { item -> vm.tap(item) }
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
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=22.dp,vertical=14.dp),verticalArrangement=Arrangement.spacedBy(15.dp),horizontalAlignment=Alignment.CenterHorizontally){
                HorizontalDivider(color=cs.outlineVariant)
                Spacer(Modifier.height(44.dp))
                Text("تقبَّل الله منك",fontFamily=readingFont,fontSize=36.sp,lineHeight=56.sp,textAlign=TextAlign.Center)
                OliveProgress(done,list.size,Modifier.width(156.dp))
                Spacer(Modifier.height(22.dp))
                HorizontalDivider(color=cs.outlineVariant)
                TextButton(home,Modifier.fillMaxWidth().testTag("home-return"),shape=tagCorners) { Text("العودة إلى الرئيسية") }
                HorizontalDivider(color=cs.outlineVariant)
                TextButton({review=true},Modifier.fillMaxWidth().testTag("review"),shape=tagCorners) { Text("مراجعة الأذكار") }
            }
          }
        } else {
          if(active>=0 && !review) {
            Row(Modifier.fillMaxWidth().padding(horizontal=22.dp,vertical=2.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
              Text("الذكر ${ar(active+1)} من ${ar(list.size)}",style=MaterialTheme.typography.labelLarge,color=cs.primary)
              OliveProgress(done,list.size,Modifier.weight(1f))
            }
            HorizontalDivider(Modifier.padding(horizontal=22.dp),color=cs.outlineVariant)
          }
          Box(Modifier.weight(1f).fillMaxWidth()) {
          LazyColumn(state=state,contentPadding=PaddingValues(22.dp,5.dp,22.dp,24.dp),verticalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxSize().testTag("session")) {
            itemsIndexed(list,key={_,i-> i.dhikr.id }) { index,item ->
                val current=index==active; val expanded=current||manualOpen==item.dhikr.id
                val ready = item.remaining>0
                Column(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(vertical=7.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                        if(expanded) {
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                if(!current) Text("الذكر ${ar(index+1)}",style=MaterialTheme.typography.labelLarge,color=cs.primary)
                                if(current) Text(repetitions(item.dhikr.repeat),style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
                                if(!current) TextButton({ manualOpen=null },Modifier.testTag("fold")) { Text("طيّ") }
                            }
                            val tap = { tapItem(item) }
                            if(ready) Surface(onClick=tap,modifier=Modifier.fillMaxWidth().semantics { role=Role.Button; stateDescription="المتبقي ${ar(item.remaining)}" }.testTag("dhikr-text"),color=Color.Transparent) {
                                ArabicDhikr(item.dhikr.text,settings.font)
                            } else ArabicDhikr(item.dhikr.text,settings.font)
                            if(item.dhikr.note.isNotEmpty()) Text(item.dhikr.note,style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
                            if(item.dhikr.virtue.isNotBlank()) TextButton({virtueId=item.dhikr.id},Modifier.testTag("virtue")) { Text("عرض الفضل") }
                            if(ready && !current) OilCounter(item,tap,compact=true)
                            if(!ready) Text("تمّ",style=MaterialTheme.typography.labelLarge,color=cs.primary)
                        } else {
                            TextButton({manualOpen=item.dhikr.id},Modifier.fillMaxWidth().testTag("item-${item.dhikr.id}")) {
                                Text(item.dhikr.text.take(56).let { if(it.length<item.dhikr.text.length) "$it…" else it },Modifier.weight(1f),maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                Spacer(Modifier.width(6.dp)); if(!ready) Text("تمّ")
                            }
                        }
                    }
                    HorizontalDivider(color=cs.outlineVariant)
                }
            }
          }
          }
          list.getOrNull(active)?.let { running ->
            Surface(color=cs.background,shadowElevation=0.dp) {
              Column(Modifier.fillMaxWidth().padding(horizontal=22.dp)) {
                HorizontalDivider(color=cs.outlineVariant)
                Box(Modifier.fillMaxWidth().padding(vertical=8.dp)) { OilCounter(running,{tapItem(running)}) }
              }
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

private fun repetitions(count:Int):String = when(count) {
    1 -> "مرة واحدة"
    2 -> "مرّتان"
    in 3..10 -> "${ar(count)} مرات"
    else -> "${ar(count)} مرة"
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
            if(intro.isNotEmpty()) ReadingParagraph(intro,scale,false,22,balanced=true)
            // Keep the original brackets in the reviewed source. Set each verse on its own
            // RTL block, so an opening bracket never floats beside the preceding invocation.
            ReadingParagraph(match.groupValues[1].trim().replace(Regex("\\s*[۞*]\\s*"), "\n"),scale,true)
            start=match.range.last+1
        }
    }
}

@Composable private fun ReadingParagraph(text:String, scale:Float, quran:Boolean, base:Int=24, balanced:Boolean=false) {
    val style=MaterialTheme.typography.bodyLarge.copy(
        fontFamily=if(quran) quranFont else readingFont,
        fontSize=(base*scale).sp,lineHeight=(46*scale).sp,
        color=MaterialTheme.colorScheme.onSurface, textAlign=TextAlign.Right, textDirection=TextDirection.Rtl,
        lineBreak=if(balanced) LineBreak.Paragraph else LineBreak.Simple, hyphens=Hyphens.None,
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
                Text("حجم خط الذكر: ${ar(kotlin.math.round(fontPreview*24).toInt())}",Modifier.fillMaxWidth(),textAlign=TextAlign.Start,style=MaterialTheme.typography.bodyLarge)
                Slider(fontPreview,{fontPreview=it},onValueChangeFinished={vm.font(fontPreview)},valueRange=(20f/24f)..(34f/24f),
                    colors=SliderDefaults.colors(thumbColor=cs.primary,activeTrackColor=cs.primary,inactiveTrackColor=cs.surfaceVariant,activeTickColor=cs.onPrimary,inactiveTickColor=cs.onSurfaceVariant),
                    modifier=Modifier.testTag("font-size").semantics{contentDescription="حجم خط الذكر"})
                HorizontalDivider(color=cs.outlineVariant)
                ReadingParagraph("معاينة حجم خط الذكر",fontPreview,false,19)
                HorizontalDivider(color=cs.outlineVariant)
                ToggleRow("اهتزاز عند العدّ",settings.haptic,"haptics",vm::haptic)
            }
            SettingSection("المظهر") {
                val options=listOf("system" to "حسب النظام","light" to "فاتح","dark" to "داكن")
                Row(Modifier.fillMaxWidth().selectableGroup(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    options.forEach { (key,label) ->
                        val active=settings.theme==key
                        Column(Modifier.weight(1f).heightIn(min=48.dp).selectable(active,role=Role.RadioButton,onClick={vm.theme(key)}).testTag("theme-$key"),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Bottom) {
                            Text(label,Modifier.padding(horizontal=2.dp,vertical=8.dp),textAlign=TextAlign.Center,color=if(active) cs.primary else cs.onSurfaceVariant,style=MaterialTheme.typography.labelLarge)
                            HorizontalDivider(thickness=if(active) 2.dp else 1.dp,color=if(active) cs.primary else cs.outlineVariant)
                        }
                    }
                }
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
                    OutlinedButton({pick=group},Modifier.fillMaxWidth().testTag("time-${group.key}")) { Text("وقت ${group.arabic}   ${clockText(reminder.minutes)}") }
                }
                HorizontalDivider(Modifier.padding(vertical=4.dp),color=cs.outlineVariant)
                ToggleRow("في الوقت بالضبط",settings.exact&&canExact,"exact") { value ->
                    if(value && !vm.scheduler.canExact() && Build.VERSION.SDK_INT>=31) {
                        exactAccess.launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:${context.packageName}")))
                    } else vm.exact(value)
                }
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
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(5.dp)) {
        HorizontalDivider(color=cs.outlineVariant)
        Text(title,Modifier.fillMaxWidth().padding(top=7.dp),fontFamily=readingFont,fontSize=23.sp,color=cs.primary,textAlign=TextAlign.Start)
        body()
    }
}

@Composable private fun ToggleRow(label:String,value:Boolean,tag:String,onChange:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=53.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
        Text(label,Modifier.weight(1f),style=MaterialTheme.typography.bodyLarge)
        val cs=MaterialTheme.colorScheme
        Switch(value,onChange,Modifier.testTag(tag).semantics{contentDescription=label},colors=SwitchDefaults.colors(checkedTrackColor=cs.primary,checkedThumbColor=cs.onPrimary,uncheckedThumbColor=cs.outline,uncheckedTrackColor=cs.surfaceVariant))
    }
}
