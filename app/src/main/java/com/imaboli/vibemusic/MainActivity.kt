package com.imaboli.vibemusic
import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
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
 val bg=if(dark)Color(0xFF080D19)else Color(0xFFF0F4FA);val fg=if(dark)Color.White else Color(0xFF172033);val muted=if(dark)Color(0xFFADB8CC)else Color(0xFF68758C);val glass=if(dark)Color(0xFF17243A).copy(alpha=.82f)else Color.White.copy(alpha=.82f);val accent=if(dark)cyan else Color(0xFF2868B8)
 var songs by remember{mutableStateOf(emptyList<Song>())};var query by remember{mutableStateOf("")};var favorites by remember{mutableStateOf(prefs.getStringSet("favorites",emptySet())?.toSet()?:emptySet())};var favOnly by remember{mutableStateOf(false)}
 var player by remember{mutableStateOf<MediaController?>(null)};var currentId by remember{mutableStateOf("")};var playing by remember{mutableStateOf(false)};var pos by remember{mutableLongStateOf(0L)};var dur by remember{mutableLongStateOf(0L)};var expanded by remember{mutableStateOf(false)};var settings by remember{mutableStateOf(false)};var playerSkin by remember{mutableIntStateOf(prefs.getInt("player_skin",0))}
 var allowed by remember{mutableStateOf(ContextCompat.checkSelfPermission(c,permission())==PackageManager.PERMISSION_GRANTED)}
 fun scan(){val base=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;val cols=arrayOf(MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST,MediaStore.Audio.Media.DURATION);val out=mutableListOf<Song>();c.contentResolver.query(base,cols,MediaStore.Audio.Media.IS_MUSIC+" != 0",null,MediaStore.Audio.Media.TITLE+" COLLATE NOCASE ASC")?.use{cur->while(cur.moveToNext()){val id=cur.getLong(0).toString();out+=Song(id,cur.getString(1)?:"Unknown",cur.getString(2)?.takeUnless{it=="<unknown>"}?:words[17],cur.getLong(3),Uri.withAppendedPath(base,id))}};songs=out}
 val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){allowed=it;if(it)scan()}
 LaunchedEffect(Unit){val token=SessionToken(c,ComponentName(c,PlaybackService::class.java));val f=MediaController.Builder(c,token).buildAsync();f.addListener({player=runCatching{f.get()}.getOrNull()},MoreExecutors.directExecutor());if(allowed)scan()}
 DisposableEffect(player){val p=player;val l=object:Player.Listener{override fun onIsPlayingChanged(v:Boolean){playing=v};override fun onMediaItemTransition(i:MediaItem?,r:Int){currentId=i?.mediaId.orEmpty()}};p?.addListener(l);onDispose{p?.removeListener(l)}}
 LaunchedEffect(player){while(true){player?.let{pos=it.currentPosition.coerceAtLeast(0);dur=it.duration.takeIf{x->x>0}?:0;playing=it.isPlaying;currentId=it.currentMediaItem?.mediaId.orEmpty()};delay(400)}}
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
 if(expanded&&current!=null)FullPlayer(current,playing,pos,dur,accent,player,playerSkin,{skin->playerSkin=skin;prefs.edit().putInt("player_skin",skin).apply()},{expanded=false},{player?.let{p->if(p.isPlaying)p.pause()else p.play()}},{player?.seekToPreviousMediaItem()},{player?.seekToNextMediaItem()},{player?.seekTo(it)},{player?.let{it.shuffleModeEnabled=!it.shuffleModeEnabled}},{player?.let{it.repeatMode=if(it.repeatMode==Player.REPEAT_MODE_ONE)Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE}})
 if(settings)AlertDialog(onDismissRequest={settings=false},containerColor=glass,title={Text(words[10],color=fg)},text={Column{Text(words[11],color=fg,fontWeight=FontWeight.Bold);ThemeMode.values().forEach{m->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(theme==m,{theme=m;prefs.edit().putString("theme",m.name).apply()});Text(words[12+m.ordinal],color=fg)}};Divider();Text(words[15],color=fg);Row(verticalAlignment=Alignment.CenterVertically){RadioButton(fa,{lang=Lang.FA;prefs.edit().putString("lang","FA").apply()});Text("فارسی",color=fg);RadioButton(!fa,{lang=Lang.EN;prefs.edit().putString("lang","EN").apply()});Text("English",color=fg)}}},confirmButton={TextButton(onClick={settings=false}){Text(words[18])}})
 }
 }
 }
}

@Composable private fun Empty(title:String,action:String,fg:Color,muted:Color,onClick:()->Unit){Box(Modifier.fillMaxWidth().fillMaxHeight(.8f),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.MusicOff,null,tint=muted,modifier=Modifier.size(52.dp));Text(title,color=fg);Button(onClick=onClick){Text(action)}}}}
@Composable private fun Art(uri:Uri,modifier:Modifier=Modifier){val c=LocalContext.current;val bmp by produceState<android.graphics.Bitmap?>(null,uri){value=withContext(Dispatchers.IO){runCatching{val r=MediaMetadataRetriever();r.setDataSource(c,uri);val b=r.embeddedPicture;r.release();b?.let{BitmapFactory.decodeByteArray(it,0,it.size)}}.getOrNull()}};Box(modifier.clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(Color(0xFF174B79),Color(0xFF68428B)))),contentAlignment=Alignment.Center){if(bmp!=null)Image(bmp!!.asImageBitmap(),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)else Icon(Icons.Default.MusicNote,null,tint=Color.White,modifier=Modifier.size(30.dp))}}
@Composable private fun SongRow(s:Song,active:Boolean,fav:Boolean,glass:Color,fg:Color,muted:Color,accent:Color,play:()->Unit,favorite:()->Unit){Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(glass).border(1.dp,Color.White.copy(alpha=.16f),RoundedCornerShape(20.dp)).clickable(onClick=play).padding(10.dp),verticalAlignment=Alignment.CenterVertically){Art(s.uri,Modifier.size(54.dp));Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text(s.title,color=if(active)accent else fg,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(s.artist,color=muted,fontSize=12.sp,maxLines=1)};IconButton(onClick=favorite){Icon(if(fav)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null,tint=if(fav)Color(0xFFFF668B)else muted)};Text(clock(s.duration),color=muted,fontSize=10.sp)}}
@Composable private fun Mini(s:Song,playing:Boolean,pos:Long,dur:Long,glass:Color,fg:Color,muted:Color,accent:Color,expand:()->Unit,toggle:()->Unit,prev:()->Unit,next:()->Unit){Column(Modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(25.dp)).background(glass).border(1.dp,Color.White.copy(alpha=.25f),RoundedCornerShape(25.dp)).clickable(onClick=expand).padding(12.dp)){Row(verticalAlignment=Alignment.CenterVertically){Art(s.uri,Modifier.size(44.dp));Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text(s.title,color=fg,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(s.artist,color=muted,fontSize=11.sp)};IconButton(onClick=prev){Icon(Icons.Default.SkipPrevious,null,tint=fg)};IconButton(onClick=toggle){Icon(if(playing)Icons.Default.PauseCircleFilled else Icons.Default.PlayCircleFilled,null,tint=accent)};IconButton(onClick=next){Icon(Icons.Default.SkipNext,null,tint=fg)}};LinearProgressIndicator(if(dur>0)pos.toFloat()/dur else 0f,Modifier.fillMaxWidth().height(3.dp),color=accent)}}
@Composable private fun FullPlayer(s:Song,playing:Boolean,pos:Long,dur:Long,accent:Color,p:MediaController?,skin:Int,setSkin:(Int)->Unit,close:()->Unit,toggle:()->Unit,prev:()->Unit,next:()->Unit,seek:(Long)->Unit,shuffle:()->Unit,repeat:()->Unit){val skins=listOf(Brush.verticalGradient(listOf(Color(0xFF142A4B),Color(0xFF090D19),Color(0xFF24153B))),Brush.linearGradient(listOf(Color(0xFF071A3B),Color(0xFF183D76),Color(0xFF5A2A85))),Brush.radialGradient(listOf(Color(0xFF385B7A),Color(0xFF101A32),Color(0xFF080D19))));Dialog(close,properties=DialogProperties(usePlatformDefaultWidth=false)){Column(Modifier.fillMaxSize().background(skins[skin]).padding(horizontal=20.dp, vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.SpaceEvenly){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=close){Icon(Icons.Default.KeyboardArrowDown,null,tint=Color.White)};Spacer(Modifier.weight(1f));Text("VIBE MUSIC",color=Color.White,fontWeight=FontWeight.Bold,letterSpacing=2.sp);Spacer(Modifier.weight(1f))};Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("GLASS","NEON","AURORA").forEachIndexed{i,label->FilterChip(selected=skin==i,onClick={setSkin(i)},label={Text(label,fontSize=10.sp)},colors=FilterChipDefaults.filterChipColors(selectedContainerColor=Color.White.copy(alpha=.24f),selectedLabelColor=Color.White,labelColor=Color.LightGray))}};Art(s.uri,Modifier.fillMaxWidth(.82f).aspectRatio(1f).clip(RoundedCornerShape(if(skin==1)36.dp else 26.dp)).border(1.dp,Color.White.copy(alpha=.35f),RoundedCornerShape(if(skin==1)36.dp else 26.dp)).padding(4.dp));Column(horizontalAlignment=Alignment.CenterHorizontally){Text(s.title,color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold,maxLines=1);Text(s.artist,color=Color.LightGray);Slider(if(dur>0)pos.coerceIn(0,dur).toFloat()else 0f,{seek(it.toLong())},valueRange=0f..dur.coerceAtLeast(1).toFloat());Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(clock(pos),color=Color.White);Text(clock(dur),color=Color.White)}};Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){IconButton(onClick=shuffle){Icon(Icons.Default.Shuffle,null,tint=if(p?.shuffleModeEnabled==true)accent else Color.White)};IconButton(onClick=prev){Icon(Icons.Default.SkipPrevious,null,tint=Color.White,modifier=Modifier.size(38.dp))};IconButton(onClick=toggle,Modifier.size(72.dp).clip(CircleShape).background(Brush.linearGradient(listOf(cyan,violet)))){Icon(if(playing)Icons.Default.Pause else Icons.Default.PlayArrow,null,tint=Color.Black,modifier=Modifier.size(40.dp))};IconButton(onClick=next){Icon(Icons.Default.SkipNext,null,tint=Color.White,modifier=Modifier.size(38.dp))};IconButton(onClick=repeat){Icon(Icons.Default.Repeat,null,tint=if(p?.repeatMode==Player.REPEAT_MODE_ONE)accent else Color.White)}}}}}
private fun permission()=if(Build.VERSION.SDK_INT>=33)Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
private fun clock(ms:Long):String{val s=(ms/1000).coerceAtLeast(0);return String.format(Locale.US,"%d:%02d",s/60,s%60)}
