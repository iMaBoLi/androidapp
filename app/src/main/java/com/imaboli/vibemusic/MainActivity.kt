package com.imaboli.vibemusic
import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.audiofx.Visualizer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.sin
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.media3.common.*
import androidx.media3.session.*
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.*
import java.util.Locale

private data class Song(val id:String,val title:String,val artist:String,val duration:Long,val uri:Uri)
private enum class ThemeMode{SYSTEM,LIGHT,DARK}
private enum class Lang{FA,EN}
private val cyan=Color(0xFF79DFFF)
private val violet=Color(0xFFB69AFF)

class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{VibeApp()}}}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun VibeApp(){
 val c=LocalContext.current;val prefs=remember{c.getSharedPreferences("vibe",0)}
 var theme by remember{mutableStateOf(runCatching{ThemeMode.valueOf(prefs.getString("theme","SYSTEM")!!)}.getOrDefault(ThemeMode.SYSTEM))}
 var lang by remember{mutableStateOf(runCatching{Lang.valueOf(prefs.getString("lang",if(Locale.getDefault().language=="fa")"FA" else "EN")!!)}.getOrDefault(Lang.EN))}
 val fa=lang==Lang.FA;val dark=when(theme){ThemeMode.SYSTEM->isSystemInDarkTheme();ThemeMode.DARK->true;ThemeMode.LIGHT->false}
 val words=if(fa)listOf("موسیقی، با حال‌وهوای تو","کتابخانه","جست‌وجوی آهنگ یا هنرمند","همه","علاقه‌مندی‌ها","آهنگ","آهنگی پیدا نشد","اسکن دوباره","دسترسی صوتی لازم است","دادن دسترسی","تنظیمات","ظاهر","طبق سیستم","روشن","تیره","زبان","در حال پخش","هنرمند ناشناس","بستن") else listOf("Music that moves with you","Your library","Search songs or artists","All songs","Favorites","songs","No music found","Rescan","Audio access required","Grant access","Settings","Appearance","System","Light","Dark","Language","Now playing","Unknown artist","Close")
 val bg=if(dark)Color(0xFF080D19)else Color(0xFFF0F4FA);val fg=if(dark)Color.White else Color(0xFF172033);val muted=if(dark)Color(0xFFADB8CC)else Color(0xFF68758C);val glass=if(glassEnabled){if(dark)Color(0xFF17243A).copy(alpha=.48f)else Color.White.copy(alpha=.48f)}else if(dark)Color(0xFF202A3A)else Color(0xFFE2E8F0);val accent=if(dark)cyan else Color(0xFF2868B8)
 var songs by remember{mutableStateOf(emptyList<Song>())};var query by remember{mutableStateOf("")};var favorites by remember{mutableStateOf(prefs.getStringSet("favorites",emptySet())?.toSet()?:emptySet())};var favOnly by remember{mutableStateOf(false)}
 var player by remember{mutableStateOf<MediaController?>(null)};var currentId by remember{mutableStateOf("")};var playing by remember{mutableStateOf(false)};var pos by remember{mutableLongStateOf(0L)};var dur by remember{mutableLongStateOf(0L)};var expanded by remember{mutableStateOf(false)};var settings by remember{mutableStateOf(false)};var playerSkin by remember{mutableIntStateOf(prefs.getInt("player_skin",0))};var glassEnabled by remember{mutableStateOf(prefs.getBoolean("glass_enabled",true))};var visualizerEnabled by remember{mutableStateOf(prefs.getBoolean("visualizer_enabled",true))};var audioPermission by remember{mutableStateOf(ContextCompat.checkSelfPermission(c,Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)};var audioLevel by remember{mutableFloatStateOf(.12f)}
 var allowed by remember{mutableStateOf(ContextCompat.checkSelfPermission(c,permission())==PackageManager.PERMISSION_GRANTED)}
 fun scan(){val base=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;val cols=arrayOf(MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST,MediaStore.Audio.Media.DURATION);val out=mutableListOf<Song>();c.contentResolver.query(base,cols,MediaStore.Audio.Media.IS_MUSIC+" != 0",null,MediaStore.Audio.Media.TITLE+" COLLATE NOCASE ASC")?.use{cur->while(cur.moveToNext()){val id=cur.getLong(0).toString();out+=Song(id,cur.getString(1)?:"Unknown",cur.getString(2)?.takeUnless{it=="<unknown>"}?:words[17],cur.getLong(3),Uri.withAppendedPath(base,id))}};songs=out}
 val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){allowed=it;if(it)scan()}
 val askAudio=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){audioPermission=it}
 LaunchedEffect(Unit){val token=SessionToken(c,ComponentName(c,PlaybackService::class.java));val f=MediaController.Builder(c,token).buildAsync();f.addListener({player=runCatching{f.get()}.getOrNull()},MoreExecutors.directExecutor());if(allowed)scan()}
 DisposableEffect(player){val p=player;val l=object:Player.Listener{override fun onIsPlayingChanged(v:Boolean){playing=v};override fun onMediaItemTransition(i:MediaItem?,r:Int){currentId=i?.mediaId.orEmpty()}};p?.addListener(l);onDispose{p?.removeListener(l)}}
 LaunchedEffect(player){while(true){player?.let{pos=it.currentPosition.coerceAtLeast(0);dur=it.duration.takeIf{x->x>0}?:0;playing=it.isPlaying;currentId=it.currentMediaItem?.mediaId.orEmpty()};delay(400)}}
 DisposableEffect(player?.audioSessionId,visualizerEnabled,audioPermission){val session=player?.audioSessionId?:0;val effect=if(visualizerEnabled&&audioPermission&&session>0)runCatching{Visualizer(session).apply{captureSize=Visualizer.getCaptureSizeRange()[1];setDataCaptureListener(object:Visualizer.OnDataCaptureListener{override fun onWaveFormDataCapture(v:Visualizer?,data:ByteArray?,rate:Int){if(data!=null&&data.isNotEmpty()){val peak=data.maxOf{ kotlin.math.abs((it.toInt() and 0xFF)-128) };audioLevel=(peak/128f).coerceIn(.04f,1f)}};override fun onFftDataCapture(v:Visualizer?,data:ByteArray?,rate:Int){}},Visualizer.getMaxCaptureRate()/2,true,false);enabled=true}}.getOrNull()else null;onDispose{runCatching{effect?.enabled=false;effect?.release()}}}
 val filtered=songs.filter{(!favOnly||it.id in favorites)&&(query.isBlank()||it.title.contains(query,true)||it.artist.contains(query,true))}
 val current=songs.firstOrNull{it.id==currentId}
 MaterialTheme(colorScheme=if(dark)darkColorScheme(primary=accent,secondary=violet,background=bg,surface=glass,onSurface=fg,onBackground=fg)else lightColorScheme(primary=accent,secondary=violet,background=bg,surface=glass,onSurface=fg,onBackground=fg)){
 CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides if(fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
 Box(Modifier.fillMaxSize().background(Brush.verticalGradient(if(dark)listOf(Color(0xFF142744),bg,Color(0xFF160F27))else listOf(Color(0xFFE0F2FF),bg,Color(0xFFF0E8FF))))){
 Column(Modifier.fillMaxSize().padding(horizontal=18.dp)){
 Spacer(Modifier.height(24.dp));Row(verticalAlignment=Alignment.CenterVertically){Text("VIBE MUSIC",color=fg,fontSize=27.sp,fontWeight=FontWeight.Black,letterSpacing=2.sp,modifier=Modifier.weight(1f));IconButton(onClick={settings=true},modifier=Modifier.size(48.dp).background(glass,CircleShape)){Icon(Icons.Default.Settings,null,tint=fg)}}
 Spacer(Modifier.height(18.dp));OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),placeholder={Text(words[2],color=muted)},leadingIcon={Icon(Icons.Default.Search,null,tint=muted)},singleLine=true,shape=RoundedCornerShape(22.dp),colors=OutlinedTextFieldDefaults.colors(unfocusedContainerColor=glass,focusedContainerColor=glass,unfocusedBorderColor=Color.Transparent,focusedBorderColor=accent,focusedTextColor=fg,unfocusedTextColor=fg))
 Spacer(Modifier.height(16.dp));Row(verticalAlignment=Alignment.CenterVertically){Text(words[1],fontSize=21.sp,fontWeight=FontWeight.Bold,color=fg,modifier=Modifier.weight(1f));Text(songs.size.toString()+" "+words[5],color=muted)}
 Row(verticalAlignment=Alignment.CenterVertically){FilterChip(!favOnly,{favOnly=false},label={Text(words[3])});Spacer(Modifier.width(8.dp));FilterChip(favOnly,{favOnly=true},label={Text(words[4])});Spacer(Modifier.weight(1f));IconButton(onClick={if(allowed)scan()else ask.launch(permission())}){Icon(Icons.Default.Refresh,null,tint=accent)}}
 AnimatedContent(targetState=favOnly,modifier=Modifier.weight(1f),label="library-page"){showFav->val visibleSongs=if(showFav)songs.filter{it.id in favorites&& (query.isBlank()||it.title.contains(query,true)||it.artist.contains(query,true))}else songs.filter{query.isBlank()||it.title.contains(query,true)||it.artist.contains(query,true)};if(!allowed)Empty(words[8],words[9],fg,muted){ask.launch(permission())}else if(visibleSongs.isEmpty())Empty(words[6],words[7],fg,muted){scan()}else LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(top=8.dp,bottom=170.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){items(visibleSongs,key={it.id}){s->SongRow(s,s.id==currentId,s.id in favorites,glass,fg,muted,accent,{val p=player?:return@SongRow;val q=songs.map{x->MediaItem.Builder().setMediaId(x.id).setUri(x.uri).setMediaMetadata(MediaMetadata.Builder().setTitle(x.title).setArtist(x.artist).build()).build()};p.setMediaItems(q,songs.indexOfFirst{it.id==s.id},0);p.prepare();p.play()}){favorites=if(s.id in favorites)favorites-s.id else favorites+s.id;prefs.edit().putStringSet("favorites",favorites).apply()}}}}
 }
 AnimatedVisibility(current!=null,Modifier.align(Alignment.BottomCenter).padding(bottom=76.dp)){current?.let{Mini(it,playing,pos,dur,glass,fg,muted,accent,{expanded=true},{player?.let{p->if(p.isPlaying)p.pause()else p.play()}},{player?.seekToPreviousMediaItem()},{player?.seekToNextMediaItem()})}};Row(Modifier.align(Alignment.BottomCenter).padding(horizontal=34.dp, vertical=10.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(glass).border(1.dp,Color.White.copy(alpha=.22f),RoundedCornerShape(28.dp)).padding(horizontal=18.dp, vertical=5.dp),horizontalArrangement=Arrangement.SpaceAround,verticalAlignment=Alignment.CenterVertically){IconButton(onClick={favOnly=false}){Icon(Icons.Default.LibraryMusic,null,tint=if(!favOnly)accent else muted)};IconButton(onClick={favOnly=true}){Icon(Icons.Default.Favorite,null,tint=if(favOnly)accent else muted)};IconButton(onClick={settings=true}){Icon(Icons.Default.Tune,null,tint=muted)}}
 if(expanded&&current!=null)FullPlayer(current,playing,pos,dur,accent,player,playerSkin,visualizerEnabled,audioLevel,{skin->playerSkin=skin;prefs.edit().putInt("player_skin",skin).apply()},{expanded=false},{player?.let{p->if(p.isPlaying)p.pause()else p.play()}},{player?.seekToPreviousMediaItem()},{player?.seekToNextMediaItem()},{player?.seekTo(it)},{player?.let{it.shuffleModeEnabled=!it.shuffleModeEnabled}},{player?.let{it.repeatMode=if(it.repeatMode==Player.REPEAT_MODE_ONE)Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE}})
 if(settings)AlertDialog(onDismissRequest={settings=false},containerColor=glass,title={Text(words[10],color=fg)},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text("Glass interface / رابط شیشه‌ای",color=fg,fontWeight=FontWeight.Bold);Row(verticalAlignment=Alignment.CenterVertically){Text(if(glassEnabled)"Glass UI" else "Standard UI",color=fg,modifier=Modifier.weight(1f));Switch(glassEnabled,{glassEnabled=it;prefs.edit().putBoolean("glass_enabled",it).apply()})};Divider();Text(words[11],color=fg,fontWeight=FontWeight.Bold);ThemeMode.values().forEach{m->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(theme==m,{theme=m;prefs.edit().putString("theme",m.name).apply()});Text(words[12+m.ordinal],color=fg)}};Divider();Text("Player visualizer",color=fg,fontWeight=FontWeight.Bold);Row(verticalAlignment=Alignment.CenterVertically){Text(if(visualizerEnabled)"Show animated bars" else "Visualizer hidden",color=fg,modifier=Modifier.weight(1f));Switch(visualizerEnabled,{if(it&&!audioPermission)askAudio.launch(Manifest.permission.RECORD_AUDIO)else{visualizerEnabled=it;prefs.edit().putBoolean("visualizer_enabled",it).apply()}})};Divider();Text(words[15],color=fg);Row(verticalAlignment=Alignment.CenterVertically){RadioButton(fa,{lang=Lang.FA;prefs.edit().putString("lang","FA").apply()});Text("فارسی",color=fg);RadioButton(!fa,{lang=Lang.EN;prefs.edit().putString("lang","EN").apply()});Text("English",color=fg)}}},confirmButton={TextButton(onClick={settings=false}){Text(words[18])}})
 }
 }
 }
}

@Composable private fun Empty(title:String,action:String,fg:Color,muted:Color,onClick:()->Unit){Box(Modifier.fillMaxWidth().fillMaxHeight(.8f),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.MusicOff,null,tint=muted,modifier=Modifier.size(52.dp));Text(title,color=fg);Button(onClick=onClick){Text(action)}}}}
@Composable private fun Art(uri:Uri,modifier:Modifier=Modifier){val c=LocalContext.current;val bmp by produceState<android.graphics.Bitmap?>(null,uri){value=withContext(Dispatchers.IO){runCatching{val r=MediaMetadataRetriever();r.setDataSource(c,uri);val b=r.embeddedPicture;r.release();b?.let{BitmapFactory.decodeByteArray(it,0,it.size)}}.getOrNull()}};Box(modifier.clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(Color(0xFF174B79),Color(0xFF68428B)))),contentAlignment=Alignment.Center){if(bmp!=null)Image(bmp!!.asImageBitmap(),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)else Icon(Icons.Default.MusicNote,null,tint=Color.White,modifier=Modifier.size(30.dp))}}
@Composable private fun SongRow(s:Song,active:Boolean,fav:Boolean,glass:Color,fg:Color,muted:Color,accent:Color,play:()->Unit,favorite:()->Unit){Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(glass).border(1.dp,Color.White.copy(alpha=.16f),RoundedCornerShape(20.dp)).clickable(onClick=play).padding(10.dp),verticalAlignment=Alignment.CenterVertically){Art(s.uri,Modifier.size(54.dp));Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text(s.title,color=if(active)accent else fg,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(s.artist,color=muted,fontSize=12.sp,maxLines=1)};IconButton(onClick=favorite){Icon(if(fav)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null,tint=if(fav)Color(0xFFFF668B)else muted)};Text(clock(s.duration),color=muted,fontSize=10.sp)}}
@Composable private fun Mini(s:Song,playing:Boolean,pos:Long,dur:Long,glass:Color,fg:Color,muted:Color,accent:Color,expand:()->Unit,toggle:()->Unit,prev:()->Unit,next:()->Unit){Column(Modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(25.dp)).background(glass).border(1.dp,Color.White.copy(alpha=.25f),RoundedCornerShape(25.dp)).clickable(onClick=expand).padding(12.dp)){Row(verticalAlignment=Alignment.CenterVertically){Art(s.uri,Modifier.size(44.dp));Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text(s.title,color=fg,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(s.artist,color=muted,fontSize=11.sp)};IconButton(onClick=prev){Icon(Icons.Default.SkipPrevious,null,tint=fg)};IconButton(onClick=toggle){Icon(if(playing)Icons.Default.PauseCircleFilled else Icons.Default.PlayCircleFilled,null,tint=accent)};IconButton(onClick=next){Icon(Icons.Default.SkipNext,null,tint=fg)}};LinearProgressIndicator(if(dur>0)pos.toFloat()/dur else 0f,Modifier.fillMaxWidth().height(3.dp),color=accent)}}
@Composable private fun FullPlayer(s:Song,playing:Boolean,pos:Long,dur:Long,accent:Color,p:MediaController?,skin:Int,visualizerEnabled:Boolean,audioLevel:Float,setSkin:(Int)->Unit,close:()->Unit,toggle:()->Unit,prev:()->Unit,next:()->Unit,seek:(Long)->Unit,shuffle:()->Unit,repeat:()->Unit){
 val ctx=LocalContext.current
 val info by produceState("Reading audio details…",s.uri){value=withContext(Dispatchers.IO){runCatching{val r=MediaMetadataRetriever();r.setDataSource(ctx,s.uri);val bitrate=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull();val rate=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE);r.release();val size=runCatching{ctx.contentResolver.openFileDescriptor(s.uri,"r")?.use{it.statSize}}.getOrNull()?:-1L;listOfNotNull(bitrate?.let{(it/1000).toString()+" kbps"},rate?.let{it+" Hz"},if(size>=0)String.format(Locale.US,"%.1f MB",size/1048576f)else null).joinToString("  •  ").ifBlank{"Audio information unavailable"}}.getOrDefault("Audio information unavailable")}}
 val transition=rememberInfiniteTransition(label="audio-bars")
 val pulse by transition.animateFloat(initialValue=.12f,targetValue=if(playing)audioLevel.coerceIn(.08f,1f) else .08f,animationSpec=infiniteRepeatable(tween(160,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="pulse")
 val labels=listOf("GLASS","VINYL","STUDIO")
 val background=when(skin){0->Brush.verticalGradient(listOf(Color(0xFF122F4D),Color(0xFF08111F),Color(0xFF30204B)));1->Brush.radialGradient(listOf(Color(0xFF593D2D),Color(0xFF17131A),Color(0xFF08090F)));else->Brush.linearGradient(listOf(Color(0xFF101A29),Color(0xFF25364A),Color(0xFF111827)))}
 Dialog(close,properties=DialogProperties(usePlatformDefaultWidth=false)){
  Column(Modifier.fillMaxSize().background(background).padding(horizontal=22.dp,vertical=14.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.SpaceBetween){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=close){Icon(Icons.Default.KeyboardArrowDown,null,tint=Color.White)};Spacer(Modifier.weight(1f));Text("VIBE MUSIC",color=Color.White,fontWeight=FontWeight.Bold,letterSpacing=2.sp);Spacer(Modifier.weight(1f));IconButton(onClick={setSkin((skin+1)%3)}){Icon(Icons.Default.Palette,null,tint=Color.White)}}
   Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){labels.forEachIndexed{i,label->FilterChip(selected=skin==i,onClick={setSkin(i)},label={Text(label,fontSize=10.sp)},colors=FilterChipDefaults.filterChipColors(selectedContainerColor=Color.White.copy(alpha=.25f),selectedLabelColor=Color.White,labelColor=Color.LightGray))}}
   when(skin){
    0->{Art(s.uri,Modifier.fillMaxWidth(.78f).aspectRatio(1f).clip(RoundedCornerShape(30.dp)).border(1.dp,Color.White.copy(alpha=.55f),RoundedCornerShape(30.dp)));Column(horizontalAlignment=Alignment.CenterHorizontally){Text(s.title,color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold,maxLines=1);Text(s.artist,color=Color.LightGray)}}
    1->{Box(Modifier.fillMaxWidth(.78f).aspectRatio(1f),contentAlignment=Alignment.Center){Canvas(Modifier.fillMaxSize()){drawCircle(Color(0xFF24242B));for(i in 1..13)drawCircle(Color.White.copy(alpha=.09f),radius=size.minDimension*(.19f+i*.027f),style=Stroke(width=1.dp.toPx()));drawCircle(Color(0xFFB88C68),radius=size.minDimension*.19f)};Art(s.uri,Modifier.fillMaxSize(.34f).clip(CircleShape).border(3.dp,Color(0xFFD8B18D),CircleShape))};Column(horizontalAlignment=Alignment.CenterHorizontally){Text(s.title,color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold,maxLines=1);Text(s.artist,color=Color(0xFFE0C8B2))}}
    else->{Row(Modifier.fillMaxWidth().height(220.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){Art(s.uri,Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)));Column(Modifier.weight(1f),verticalArrangement=Arrangement.Center){Text("NOW PLAYING",color=cyan,fontSize=10.sp,letterSpacing=2.sp);Text(s.title,color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Black);Text(s.artist,color=Color.LightGray)}}}
   }
   if(visualizerEnabled)Canvas(Modifier.fillMaxWidth().height(54.dp).padding(horizontal=5.dp)){val count=42;val gap=size.width/count*.32f;val barW=(size.width-gap*(count-1))/count;for(i in 0 until count){val wave=(.18f+((sin(i*1.73f+pulse*5)+1f)/2f)*pulse).coerceIn(.08f,.98f);val h=size.height*wave;drawRoundRect(Color(0xFF8DE5FF).copy(alpha=.45f+wave*.5f),androidx.compose.ui.geometry.Offset(i*(barW+gap),(size.height-h)/2),androidx.compose.ui.geometry.Size(barW,h),androidx.compose.ui.geometry.CornerRadius(barW))}}
   Text(info,color=Color.White.copy(alpha=.78f),fontSize=11.sp,maxLines=1)
   Column {Slider(if(dur>0)pos.coerceIn(0,dur).toFloat()else 0f,{seek(it.toLong())},valueRange=0f..dur.coerceAtLeast(1).toFloat());Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(clock(pos),color=Color.White);Text(clock(dur),color=Color.White)}}
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){IconButton(onClick=shuffle){Icon(Icons.Default.Shuffle,null,tint=if(p?.shuffleModeEnabled==true)accent else Color.White)};IconButton(onClick=prev){Icon(Icons.Default.SkipPrevious,null,tint=Color.White,modifier=Modifier.size(38.dp))};IconButton(onClick=toggle,Modifier.size(72.dp).clip(CircleShape).background(Brush.linearGradient(listOf(cyan,violet)))){Icon(if(playing)Icons.Default.Pause else Icons.Default.PlayArrow,null,tint=Color.Black,modifier=Modifier.size(40.dp))};IconButton(onClick=next){Icon(Icons.Default.SkipNext,null,tint=Color.White,modifier=Modifier.size(38.dp))};IconButton(onClick=repeat){Icon(Icons.Default.Repeat,null,tint=if(p?.repeatMode==Player.REPEAT_MODE_ONE)accent else Color.White)}}
  }
 }
}
private fun permission()=if(Build.VERSION.SDK_INT>=33)Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
private fun clock(ms:Long):String{val s=(ms/1000).coerceAtLeast(0);return String.format(Locale.US,"%d:%02d",s/60,s%60)}
