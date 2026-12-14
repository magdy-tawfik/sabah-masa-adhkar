package com.magdytawfik.sabahmasa

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

internal val paperLight = lightColorScheme(
    primary=Color(0xFF4E6B3A),onPrimary=Color(0xFFFFFFFF),primaryContainer=Color(0xFFDCE8CC),onPrimaryContainer=Color(0xFF1B2C10),
    secondary=Color(0xFF7D6E4E),onSecondary=Color.White,secondaryContainer=Color(0xFFEFE6D0),onSecondaryContainer=Color(0xFF342A17),
    tertiary=Color(0xFF9A6644),onTertiary=Color.White,tertiaryContainer=Color(0xFFF0DFD0),onTertiaryContainer=Color(0xFF3A2416),
    background=Color(0xFFFAF7EF),onBackground=Color(0xFF23261E),surface=Color(0xFFFFFDF7),
    surfaceContainerLowest=Color(0xFFFFFDF7),surfaceContainerLow=Color(0xFFF4F0E4),surfaceContainer=Color(0xFFEEE9DB),surfaceContainerHigh=Color(0xFFE7E1D1),surfaceContainerHighest=Color(0xFFE7E1D1),
    onSurface=Color(0xFF23261E),onSurfaceVariant=Color(0xFF55594B),surfaceVariant=Color(0xFFF4F0E4),
    outline=Color(0xFFC9C2AE),outlineVariant=Color(0xFFE3DDCC),error=Color(0xFFA8322A)
)
internal val paperDark = darkColorScheme(
    primary=Color(0xFFB5CF9C),onPrimary=Color(0xFF202C17),primaryContainer=Color(0xFF343E29),onPrimaryContainer=Color(0xFFE8E4D6),
    secondary=Color(0xFFD0C5A4),onSecondary=Color(0xFF262A1F),secondaryContainer=Color(0xFF343628),onSecondaryContainer=Color(0xFFE8E4D6),
    tertiary=Color(0xFFD2A990),onTertiary=Color(0xFF2C1F16),tertiaryContainer=Color(0xFF392D23),onTertiaryContainer=Color(0xFFE8E4D6),
    background=Color(0xFF14160F),onBackground=Color(0xFFE8E4D6),surface=Color(0xFF1C1F16),surfaceVariant=Color(0xFF262A1F),
    surfaceContainerLowest=Color(0xFF14160F),surfaceContainerLow=Color(0xFF1C1F16),surfaceContainer=Color(0xFF262A1F),surfaceContainerHigh=Color(0xFF2E3126),surfaceContainerHighest=Color(0xFF34372C),
    onSurface=Color(0xFFE8E4D6),onSurfaceVariant=Color(0xFFB9B6A6),outline=Color(0xFF969684),outlineVariant=Color(0xFF363A2F)
)
internal val amiriBold = FontFamily(Font(R.font.amiri_bold, FontWeight.Bold))

@Composable internal fun OliveProgress(done:Int,total:Int, modifier:Modifier=Modifier) {
    val ink=MaterialTheme.colorScheme.primary
    val pale=MaterialTheme.colorScheme.outline
    val nodes=7
    val lit=if(total==0) 0 else if(done>=total) nodes else done*nodes/total
    Canvas(modifier.height(30.dp).semantics { contentDescription="تقدّم ورد اليوم: ${ar(done)} من ${ar(total)}" }) {
        val m=10.dp.toPx(); val span=size.width-2*m
        drawLine(pale.copy(alpha=.85f),Offset(m,size.height*.60f),Offset(size.width-m,size.height*.54f),1.dp.toPx(),StrokeCap.Round)
        repeat(nodes) { j ->
            val x=size.width-m-(j+.65f)*span/nodes
            val y=size.height*.58f
            val dir=if(j%2==0) -1 else 1
            val p=androidx.compose.ui.graphics.Path().apply {
                moveTo(x,y); quadraticTo(x-2.dp.toPx(),y+dir*9.dp.toPx(),x-9.dp.toPx(),y+dir*11.dp.toPx())
                quadraticTo(x-13.dp.toPx(),y+dir*3.dp.toPx(),x,y); close()
            }
            if(j<lit) drawPath(p,ink.copy(alpha=.78f)) else drawPath(p,pale.copy(alpha=.64f),style=Stroke(1.dp.toPx()))
        }
    }
}

@Composable internal fun OilCounter(item:Item, tap:()->Unit, compact:Boolean=false,sessionPulse:Int?=null,slow:Boolean=false) {
    val cs=MaterialTheme.colorScheme
    val progress=remember { Animatable(1f) }
    var pulses by remember { mutableIntStateOf(0) }
    val version=sessionPulse ?: pulses
    LaunchedEffect(version,item.dhikr.id) { if(version>0) { progress.snapTo(0f); progress.animateTo(1f,tween(if(slow) 780 else 300,easing=LinearOutSlowInEasing)) } else progress.snapTo(1f) }
    val number=item.remaining
    val action={ if(sessionPulse==null) pulses++; tap() }
    Box(Modifier.fillMaxWidth().height(if(compact) 88.dp else 105.dp).clip(CircleShape).background(cs.surfaceContainerLow)
        .clickable(onClickLabel="العدّ",role=Role.Button,onClick=action)
        .semantics { liveRegion=LiveRegionMode.Polite; stateDescription="المتبقي ${ar(number)}" }.testTag("count-${item.dhikr.id}"),
        contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val rad=39.dp.toPx()
            drawCircle(cs.outline.copy(alpha=.85f),rad,style=Stroke(1.dp.toPx()))
            if(progress.value < 1f) drawCircle(cs.primary.copy(alpha=(1f-progress.value)*.20f),rad*(.36f+progress.value*.74f))
        }
        Text(ar(number),fontFamily=amiriBold,fontWeight=FontWeight.Bold,fontSize=62.sp,lineHeight=70.sp,color=cs.primary.copy(alpha=.70f))
    }
}

@Composable internal fun CycleStillness(done: Boolean, content:@Composable ()->Unit) {
    var show by remember { mutableStateOf(false) }
    val arc=remember { Animatable(0f) }
    val fade=remember { Animatable(1f) }
    LaunchedEffect(done) {
        if(done) {
            arc.animateTo(360f,tween(300,easing=LinearOutSlowInEasing))
            fade.animateTo(0f,tween(300)); kotlinx.coroutines.delay(1000); show=true
        } else { show=false; arc.snapTo(0f); fade.snapTo(1f) }
    }
    val ink=MaterialTheme.colorScheme.primary
    if(show) content() else Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
        Canvas(Modifier.size(70.dp)) { drawArc(ink.copy(alpha=fade.value*.72f),-90f,arc.value,false,style=Stroke(1.dp.toPx(),cap=StrokeCap.Round)) }
    }
}

@Composable internal fun HistoryCalendar(done:Map<java.time.LocalDate,Float>, back:()->Unit) {
    val cs=MaterialTheme.colorScheme
    val locale=java.util.Locale.forLanguageTag("ar-EG")
    val monthFormat=java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy",locale).withDecimalStyle(java.time.format.DecimalStyle.of(locale))
    val today=java.time.LocalDate.now()
    var monthShift by remember { mutableIntStateOf(0) }
    val month=java.time.YearMonth.from(today).plusMonths(monthShift.toLong())
    val offset=(month.atDay(1).dayOfWeek.value+1)%7
    val weekdays=listOf("س","ح","ن","ث","ر","خ","ج")
    Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(24.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            TextButton(back,Modifier.testTag("history-back")){Text("رجوع")}
            Text("أثر الأيام",Modifier.weight(1f),style=MaterialTheme.typography.headlineMedium)
        }
        Text("علامات بسيطة لما قرأته، دون مقارنة بين الأيام.",style=MaterialTheme.typography.bodyLarge,color=cs.onSurfaceVariant)
        OutlinedCard(Modifier.fillMaxWidth().testTag("history-calendar"),colors=CardDefaults.outlinedCardColors(containerColor=cs.surface),border=androidx.compose.foundation.BorderStroke(1.dp,cs.outlineVariant)) {
            Column(Modifier.padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                    TextButton({monthShift--},Modifier.testTag("history-previous")){Text("‹",fontSize=24.sp)}
                    Text(month.atDay(1).format(monthFormat),style=MaterialTheme.typography.titleLarge)
                    TextButton({monthShift++},Modifier.testTag("history-next"),enabled=monthShift<0){Text("›",fontSize=24.sp)}
                }
                Row(Modifier.fillMaxWidth()) { weekdays.forEach{ Box(Modifier.weight(1f),contentAlignment=Alignment.Center){Text(it,style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)} } }
                for(w in 0..5) {
                    Row(Modifier.fillMaxWidth()) {
                        for(d in 0..6) {
                            val day=w*7+d-offset+1
                            val date=if(day in 1..month.lengthOfMonth()) month.atDay(day) else null
                            Box(Modifier.weight(1f).height(24.dp),contentAlignment=Alignment.Center){
                                if(date!=null && !date.isAfter(today)) {
                                    val tint=cs.primary.copy(alpha=(done[date]?.let{.30f+it*.62f} ?: .14f).coerceIn(0f,1f))
                                    Canvas(Modifier.size(7.dp).semantics { contentDescription="${ar(day)} ${date.format(java.time.format.DateTimeFormatter.ofPattern("MMMM",locale))}" }){drawCircle(tint)}
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
