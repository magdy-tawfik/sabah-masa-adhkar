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

private val light = lightColorScheme(primary=Color(0xFF4E6B3A),onPrimary=Color.White,primaryContainer=Color(0xFFDEECCC),onPrimaryContainer=Color(0xFF21351A),secondary=Color(0xFF526447),onSecondary=Color.White,secondaryContainer=Color(0xFFE1EAD8),onSecondaryContainer=Color(0xFF23331B),tertiary=Color(0xFF57634D),onTertiary=Color.White,tertiaryContainer=Color(0xFFE6ECDD),onTertiaryContainer=Color(0xFF273320),background=Color(0xFFF8F7EF),onBackground=Color(0xFF22271D),surface=Color(0xFFFFFEF6),surfaceContainerLowest=Color(0xFFFFFEF6),surfaceContainerLow=Color(0xFFFAF9EF),surfaceContainer=Color(0xFFF4F5E9),surfaceContainerHigh=Color(0xFFEDF0E2),surfaceContainerHighest=Color(0xFFE7EBDB),surfaceBright=Color(0xFFFFFEF6),surfaceDim=Color(0xFFE4E9D9),onSurface=Color(0xFF22271D),surfaceVariant=Color(0xFFEAEDDF),onSurfaceVariant=Color(0xFF515A48),outline=Color(0xFF707A66),outlineVariant=Color(0xFFDBE1D1))
private val dark = darkColorScheme(primary=Color(0xFFB8D49D),onPrimary=Color(0xFF243A19),primaryContainer=Color(0xFF374C29),onPrimaryContainer=Color(0xFFE0F1CC),secondary=Color(0xFFBACBAA),onSecondary=Color(0xFF26341E),secondaryContainer=Color(0xFF36482E),onSecondaryContainer=Color(0xFFDEECCF),tertiary=Color(0xFFC1CCB6),onTertiary=Color(0xFF2B3825),tertiaryContainer=Color(0xFF3C4934),onTertiaryContainer=Color(0xFFE3EAD8),background=Color(0xFF171D14),onBackground=Color(0xFFE9EEE2),surface=Color(0xFF21291C),surfaceContainerLowest=Color(0xFF161D13),surfaceContainerLow=Color(0xFF20281B),surfaceContainer=Color(0xFF252E20),surfaceContainerHigh=Color(0xFF2B3625),surfaceContainerHighest=Color(0xFF34412C),surfaceBright=Color(0xFF3A4632),surfaceDim=Color(0xFF171D14),onSurface=Color(0xFFE9EEE2),surfaceVariant=Color(0xFF303C29),onSurfaceVariant=Color(0xFFD1DCC6),outline=Color(0xFF9BA88D),outlineVariant=Color(0xFF414F38))
private val uiFont = FontFamily(Font(R.font.noto_arabic, FontWeight.Normal))
private val readingFont = FontFamily(Font(R.font.amiri))
private val quranFont = FontFamily(Font(R.font.amiri_quran))
private val corners = RoundedCornerShape(16.dp)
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
    val typography = Typography().let {
        it.copy(headlineLarge=it.headlineLarge.copy(fontFamily=uiFont,fontWeight=FontWeight.Bold),headlineMedium=it.headlineMedium.copy(fontFamily=uiFont,fontWeight=FontWeight.Bold),
            titleLarge=it.titleLarge.copy(fontFamily=uiFont,fontWeight=FontWeight.SemiBold),titleMedium=it.titleMedium.copy(fontFamily=uiFont,fontWeight=FontWeight.SemiBold),
            bodyLarge=it.bodyLarge.copy(fontFamily=uiFont),bodyMedium=it.bodyMedium.copy(fontFamily=uiFont),bodySmall=it.bodySmall.copy(fontFamily=uiFont),
            labelLarge=it.labelLarge.copy(fontFamily=uiFont,fontWeight=FontWeight.Medium),labelMedium=it.labelMedium.copy(fontFamily=uiFont))
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme=if(darkMode) dark else light,typography=typography,shapes=Shapes(extraSmall=corners,small=corners,medium=corners,large=corners,extraLarge=corners)) {
            Surface(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.safeDrawing).semantics{testTagsAsResourceId=true}) {
                    if (error) Text("تعذّر تحميل الأذكار. حاول فتح التطبيق من جديد.",Modifier.align(Alignment.Center).padding(24.dp))
                    else if(rows.isEmpty()) CircularProgressIndicator(Modifier.align(Alignment.Center).size(34.dp))
                    else NavHost(nav, startDestination="home") {
                        composable("home") { Home(rows,remember(minute){activeWindow(ZonedDateTime.now())},{ nav.navigate("settings") },{ vm.rememberSession(it); nav.navigate(it.key) }) }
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

@Composable private fun Glyph(isMorning: Boolean, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(27.dp)) {
        val r=size.minDimension/3.9f
        if(isMorning) {
            drawCircle(tint,r,style=Stroke(width=2.dp.toPx()))
            repeat(8) { idx -> val angle=idx*Math.PI/4; val dx=cos(angle).toFloat(); val dy=sin(angle).toFloat();
                drawLine(tint,center+Offset(dx*r*1.42f,dy*r*1.42f),center+Offset(dx*r*1.83f,dy*r*1.83f),2.dp.toPx(),StrokeCap.Round) }
        } else drawArc(tint,65f,248f,false,topLeft=Offset(r*.55f,r*.38f),size=androidx.compose.ui.geometry.Size(r*2.7f,r*2.7f),style=Stroke(width=2.dp.toPx(),cap=StrokeCap.Round))
    }
}
@Composable private fun Home(rows:List<Item>,highlight:Group?,prefs:()->Unit,open:(Group)->Unit) {
    val cs=MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=22.dp,vertical=16.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Text("الوِرْدُ اليَوْمِيّ",style=MaterialTheme.typography.titleMedium,color=cs.primary)
            OutlinedButton(prefs,Modifier.testTag("settings")) { Text("الإعدادات") }
        }
        Surface(color=cs.primaryContainer,shape=corners,modifier=Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal=20.dp,vertical=21.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE، d MMMM",arabic).withDecimalStyle(java.time.format.DecimalStyle.of(arabic))),color=cs.onPrimaryContainer,style=MaterialTheme.typography.bodyMedium)
                Text("أذكار الصباح\nوالمساء",style=MaterialTheme.typography.headlineLarge,color=cs.onPrimaryContainer)
                Text("وردك اليومي، خطوة بخطوة",style=MaterialTheme.typography.bodyMedium,color=cs.onPrimaryContainer)
            }
        }
        Text("اختر وردك",style=MaterialTheme.typography.titleLarge)
        Group.entries.forEach { group ->
            val list=rows.filter { it.dhikr.category==group.key }; val done=list.count { it.remaining==0 }; val fraction=if(list.isEmpty()) 0f else done.toFloat()/list.size
            val selected=highlight==group
            OutlinedCard(onClick={open(group)},modifier=Modifier.fillMaxWidth().testTag(group.key),shape=corners,
                colors=CardDefaults.outlinedCardColors(containerColor=if(selected) cs.surfaceVariant else cs.surface),
                border=androidx.compose.foundation.BorderStroke(1.dp,if(selected) cs.primary else cs.outlineVariant)) {
                Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(42.dp).background(cs.primaryContainer,CircleShape),contentAlignment=Alignment.Center){ Glyph(group==Group.MORNING,cs.onPrimaryContainer) }
                        Column(Modifier.weight(1f)) {
                            Text(group.title,style=MaterialTheme.typography.titleLarge)
                            Text(if(done==list.size&&list.isNotEmpty()) "اكتمل ورد اليوم" else if(selected) "الوقت المناسب الآن" else "${ar(list.size)} ذكرًا",style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
                        }
                        Text("‹",fontSize=28.sp,color=cs.primary)
                    }
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        LinearProgressIndicator(progress={fraction},modifier=Modifier.weight(1f).height(5.dp),trackColor=cs.outlineVariant)
                        Text("${ar((fraction*100).toInt())}٪",style=MaterialTheme.typography.labelMedium,color=cs.onSurfaceVariant)
                    }
                }
            }
        }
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
        Column(Modifier.fillMaxWidth().padding(horizontal=22.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Text("إنجاز اليوم",style=MaterialTheme.typography.labelLarge,color=cs.primary)
                Text("${ar(done)} من ${ar(list.size)}",style=MaterialTheme.typography.labelLarge)
            }
            LinearProgressIndicator(progress={if(list.isEmpty()) 0f else done.toFloat()/list.size},modifier=Modifier.fillMaxWidth().height(6.dp),trackColor=cs.outlineVariant)
        }
        if(completed && !review) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(15.dp,Alignment.CenterVertically),horizontalAlignment=Alignment.CenterHorizontally){
                Box(Modifier.size(70.dp).background(cs.primaryContainer,CircleShape),contentAlignment=Alignment.Center){ Text("✓",fontSize=32.sp,color=cs.onPrimaryContainer) }
                Text("أتممت ورد ${group.arabic}",style=MaterialTheme.typography.headlineMedium,textAlign=TextAlign.Center)
                Text("تقبَّل الله منك",style=MaterialTheme.typography.bodyLarge,textAlign=TextAlign.Center)
                Button(home,Modifier.fillMaxWidth().testTag("home-return")) { Text("العودة إلى الرئيسية") }
                TextButton({review=true},Modifier.testTag("review")) { Text("مراجعة الأذكار") }
            }
        } else {
          LazyColumn(state=state,contentPadding=PaddingValues(22.dp,10.dp,22.dp,86.dp),verticalArrangement=Arrangement.spacedBy(10.dp),modifier=Modifier.weight(1f).testTag("session")) {
            itemsIndexed(list,key={_,i-> i.dhikr.id }) { index,item ->
                val current=index==active; val expanded=current||manualOpen==item.dhikr.id
                val ready = item.remaining>0
                val cardColor by animateColorAsState(if(current) cs.surface else cs.background,label="card")
                OutlinedCard(Modifier.fillMaxWidth(),colors=CardDefaults.outlinedCardColors(containerColor=cardColor),border=androidx.compose.foundation.BorderStroke(1.dp,if(current) cs.primary else cs.outlineVariant)) {
                    Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        if(expanded) {
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                Text("الذكر ${ar(index+1)}",style=MaterialTheme.typography.labelLarge,color=cs.primary)
                                if(!current) TextButton({ manualOpen=null },Modifier.testTag("fold")) { Text("طيّ") }
                            }
                            val tap = { tapItem(item) }
                            if(ready) Surface(onClick=tap,modifier=Modifier.fillMaxWidth().semantics { role=Role.Button; stateDescription="المتبقي ${ar(item.remaining)} من ${ar(item.dhikr.repeat)}" }.testTag("dhikr-text"),color=Color.Transparent) {
                                ArabicDhikr(item.dhikr.text,settings.font)
                            } else ArabicDhikr(item.dhikr.text,settings.font)
                            if(item.dhikr.note.isNotEmpty()) Text(item.dhikr.note,style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
                            if(item.dhikr.virtue.isNotBlank()) OutlinedButton({virtueId=item.dhikr.id},Modifier.testTag("virtue")) { Text("عرض الفضل") }
                            if(ready && !current) CountButton(item,tap)
                            if(!ready) Text("تمّ",style=MaterialTheme.typography.labelLarge,color=cs.primary)
                        } else {
                            TextButton({manualOpen=item.dhikr.id},Modifier.fillMaxWidth().testTag("item-${item.dhikr.id}")) {
                                Text(item.dhikr.text.take(56).let { if(it.length<item.dhikr.text.length) "$it…" else it },Modifier.weight(1f),maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                Spacer(Modifier.width(6.dp)); Text(if(ready) "${ar(item.remaining)} متبقٍّ" else "✓ تمّ")
                            }
                        }
                    }
                }
            }
          }
          list.getOrNull(active)?.let { running ->
            Surface(color=cs.background,shadowElevation=0.dp) {
              Box(Modifier.fillMaxWidth().padding(horizontal=22.dp,vertical=9.dp)) { CountButton(running){tapItem(running)} }
            }
          }
        }
    }
    if(reset) AlertDialog(onDismissRequest={reset=false},title={Text("إعادة ضبط ورد ${group.arabic}؟")},text={Text("سيبدأ هذا الورد من جديد اليوم فقط.")},confirmButton={TextButton({vm.reset(group); reset=false; review=false; manualOpen=null},Modifier.testTag("confirm-reset")){Text("إعادة الضبط")}},dismissButton={TextButton({reset=false},Modifier.testTag("cancel-reset")){Text("إلغاء")}})
    list.firstOrNull { it.dhikr.id==virtueId && it.dhikr.virtue.isNotBlank() }?.let { item -> ModalBottomSheet(onDismissRequest={virtueId=null},containerColor=cs.surface,contentColor=cs.onSurface) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=24.dp).padding(bottom=28.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("الفضل",style=MaterialTheme.typography.titleLarge)
            Text(item.dhikr.virtue,style=MaterialTheme.typography.bodyLarge)
            FilledTonalButton({virtueId=null},Modifier.fillMaxWidth().testTag("close-virtue")){Text("إغلاق")}
        }
    } }
}

@Composable private fun CountButton(item: Item, tap: () -> Unit) {
    Button(tap,Modifier.fillMaxWidth().heightIn(min=52.dp).semantics { liveRegion=LiveRegionMode.Polite }.testTag("count-${item.dhikr.id}")) {
        Text("اضغط للعدّ   •   المتبقّي ${ar(item.remaining)}",textAlign=TextAlign.Center)
    }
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
            if(intro.isNotEmpty()) ReadingParagraph(intro,scale,false,25)
            // Keep the original brackets in the reviewed source. Set each verse on its own
            // RTL block, so an opening bracket never floats beside the preceding invocation.
            ReadingParagraph(match.groupValues[1].trim(),scale,true)
            start=match.range.last+1
        }
    }
}

@Composable private fun ReadingParagraph(text:String, scale:Float, quran:Boolean, base:Int=26) {
    val style=MaterialTheme.typography.bodyLarge.copy(
        fontFamily=if(quran) quranFont else readingFont,
        fontSize=(base*scale).sp,lineHeight=((if(quran) 52 else 43)*scale).sp,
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
        Column(Modifier.fillMaxSize().testTag("settings-scroll").verticalScroll(rememberScrollState()).padding(horizontal=22.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(15.dp)) {
            SettingSection("القراءة") {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                    Text("حجم خط الذكر",style=MaterialTheme.typography.bodyLarge)
                    Text("${ar((fontPreview*100).toInt())}٪",color=cs.primary)
                }
                Slider(fontPreview,{fontPreview=it},onValueChangeFinished={vm.font(fontPreview)},valueRange=.8f..1.65f, steps=16,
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
                        FilterChip(settings.theme==key,{vm.theme(key)},{Text(label,textAlign=TextAlign.Center)},modifier=Modifier.weight(1f).testTag("theme-$key"),colors=FilterChipDefaults.filterChipColors(selectedContainerColor=cs.primaryContainer,selectedLabelColor=cs.onPrimaryContainer))
                    }
                }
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
    OutlinedCard(Modifier.fillMaxWidth(),colors=CardDefaults.outlinedCardColors(containerColor=cs.surface),border=androidx.compose.foundation.BorderStroke(1.dp,cs.outlineVariant)) {
        Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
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
