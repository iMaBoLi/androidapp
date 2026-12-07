package com.imaboli.vibemusic

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay
import java.util.Locale

private data class Song(val id:String,val title:String,val artist:String,val album:String,val duration:Long,val uri:Uri)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); setContent { VibeApp() } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VibeApp() {
    val context= LocalContext.current
    val bg=Color(0xFF101114); val panel=Color(0xFF1B1D22); val lime=Color(0xFFB7F36B)
    var songs by remember { mutableStateOf(emptyList<Song>()) }
    var query by remember { mutableStateOf("") }
    var favorites by remember { mutableStateOf(emptySet<String>()) }
    var favoriteOnly by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaController?>(null) }
    var playing by remember { mutableStateOf(false) }
    var currentId by remember { mutableStateOf("") }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var allowed by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, audioPermission())==PackageManager.PERMISSION_GRANTED) }

    fun scan() {
        val out= mutableListOf<Song>(); val collection=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection=arrayOf(MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST,MediaStore.Audio.Media.ALBUM,MediaStore.Audio.Media.DURATION)
        context.contentResolver.query(collection,projection,"${MediaStore.Audio.Media.IS_MUSIC} != 0",null,"${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC")?.use { c ->
            val id=c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID); val title=c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artist=c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST); val album=c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM); val dur=c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            while(c.moveToNext()) {
                val key=c.getLong(id).toString()
                out += Song(key,c.getString(title)?: "بدون عنوان",c.getString(artist)?.takeUnless{it=="<unknown>"}?:"هنرمند ناشناس",c.getString(album)?.takeUnless{it=="<unknown>"}?:"آلبوم ناشناس",c.getLong(dur),Uri.withAppendedPath(collection,key))
            }
        }
        songs=out
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed=it; if(it) scan() }
    LaunchedEffect(Unit) {
        val token=SessionToken(context,ComponentName(context,PlaybackService::class.java))
        val future=MediaController.Builder(context,token).buildAsync()
        future.addListener({ player=runCatching{future.get()}.getOrNull() },MoreExecutors.directExecutor())
        if(allowed) scan()
        favorites=context.getSharedPreferences("vibe",0).getStringSet("favorites",emptySet())?.toSet()?:emptySet()
    }
    DisposableEffect(player) {
        val p=player
        val listener=object:Player.Listener {
            override fun onIsPlayingChanged(value:Boolean){playing=value}
            override fun onMediaItemTransition(item:MediaItem?,reason:Int){currentId=item?.mediaId.orEmpty()}
        }
        p?.addListener(listener); onDispose{p?.removeListener(listener)}
    }
    LaunchedEffect(player) {
        while(true){player?.let{position=it.currentPosition.coerceAtLeast(0);duration=it.duration.takeIf{d->d>0}?:0;playing=it.isPlaying;currentId=it.currentMediaItem?.mediaId.orEmpty()};delay(500)}
    }
    val visible=songs.filter{(!favoriteOnly||it.id in favorites)&&(query.isBlank()||it.title.contains(query,true)||it.artist.contains(query,true)||it.album.contains(query,true))}
    val current=songs.firstOrNull{it.id==currentId}

    MaterialTheme(colorScheme=darkColorScheme(background=bg,surface=panel,primary=lime,onPrimary=Color(0xFF151711),onBackground=Color.White,onSurface=Color.White,secondary=Color.LightGray)) {
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(Modifier.fillMaxSize().background(bg)) {
                Column(Modifier.fillMaxSize().padding(horizontal=20.dp)) {
                    Spacer(Modifier.height(24.dp))
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("VIBE MUSIC",color=lime,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp)
                            Text("موسیقی تو، حال خوب تو",fontSize=25.sp,fontWeight=FontWeight.Bold)
                        }
                        Box(Modifier.size(46.dp).clip(CircleShape).background(panel),contentAlignment=Alignment.Center){Icon(Icons.Default.GraphicEq,null,tint=lime,modifier=Modifier.size(26.dp))}
                    }
                    Spacer(Modifier.height(20.dp))
                    OutlinedTextField(value=query,onValueChange={query=it},modifier=Modifier.fillMaxWidth(),placeholder={Text("جست‌وجوی آهنگ، هنرمند یا آلبوم…")},leadingIcon={Icon(Icons.Default.Search,null)},singleLine=true,shape=RoundedCornerShape(18.dp),colors=OutlinedTextFieldDefaults.colors(unfocusedContainerColor=panel,focusedContainerColor=panel,unfocusedBorderColor=Color.Transparent,focusedBorderColor=lime))
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment=Alignment.CenterVertically){Text("کتابخانه",fontSize=21.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Text("${songs.size} آهنگ",color=Color.LightGray,fontSize=13.sp)}
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        FilterChip(selected=!favoriteOnly,onClick={favoriteOnly=false},label={Text("همه آهنگ‌ها")})
                        Spacer(Modifier.width(8.dp))
                        FilterChip(selected=favoriteOnly,onClick={favoriteOnly=true},label={Text("علاقه‌مندی‌ها")},leadingIcon={Icon(Icons.Default.Favorite,null,modifier=Modifier.size(16.dp))})
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick={if(allowed)scan() else permission.launch(audioPermission())}){Icon(Icons.Default.Refresh,"اسکن مجدد",tint=lime)}
                    }
                    if(!allowed) {
                        Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.FolderOpen,null,tint=lime,modifier=Modifier.size(50.dp));Text("برای نمایش آهنگ‌ها دسترسی صوتی لازم است");Button(onClick={permission.launch(audioPermission())}){Text("دادن دسترسی")}}}
                    } else if(visible.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.MusicOff,null,tint=Color.Gray,modifier=Modifier.size(48.dp));Text(if(songs.isEmpty())"هنوز آهنگی پیدا نکردم" else "نتیجه‌ای پیدا نشد",color=Color.LightGray);if(songs.isEmpty())Text("فایل‌های موسیقی گوشی را اسکن کن",color=Color.Gray,fontSize=12.sp)}}
                    } else {
                        LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(bottom=if(current!=null)112.dp else 24.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                            items(visible,key={it.id}) { song ->
                                SongRow(song,song.id==currentId,song.id in favorites,{
                                    val p=player?:return@SongRow
                                    val queue=songs.map{s->MediaItem.Builder().setMediaId(s.id).setUri(s.uri).setMediaMetadata(MediaMetadata.Builder().setTitle(s.title).setArtist(s.artist).setAlbumTitle(s.album).build()).build()}
                                    p.setMediaItems(queue,songs.indexOfFirst{it.id==song.id},0L);p.prepare();p.play()
                                },{
                                    favorites=if(song.id in favorites)favorites-song.id else favorites+song.id
                                    context.getSharedPreferences("vibe",0).edit().putStringSet("favorites",favorites).apply()
                                })
                            }
                        }
                    }
                }
                AnimatedVisibility(visible=current!=null,modifier=Modifier.align(Alignment.BottomCenter)) {
                    current?.let { MiniPlayer(it,playing,position,duration,{player?.let{p->if(p.isPlaying)p.pause() else p.play()}},{player?.seekToNextMediaItem()},{player?.seekToPreviousMediaItem()},{player?.seekTo(it)}) }
                }
            }
        }
    }
}

@Composable
private fun SongRow(song:Song,active:Boolean,favorite:Boolean,onPlay:()->Unit,onFavorite:()->Unit) {
    val lime=MaterialTheme.colorScheme.primary
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if(active)Color(0xFF282D22)else Color.Transparent).clickable(onClick=onPlay).padding(horizontal=10.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF292C32)),contentAlignment=Alignment.Center){Icon(if(active)Icons.Default.Equalizer else Icons.Default.MusicNote,null,tint=if(active)lime else Color.LightGray)}
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)){Text(song.title,maxLines=1,overflow=TextOverflow.Ellipsis,color=if(active)lime else Color.White,fontWeight=FontWeight.SemiBold);Text(song.artist,maxLines=1,overflow=TextOverflow.Ellipsis,color=Color(0xFF9B9EA7),fontSize=12.sp)}
        IconButton(onClick=onFavorite){Icon(if(favorite)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null,tint=if(favorite)Color(0xFFFF7088)else Color.Gray,modifier=Modifier.size(20.dp))}
        Text(time(song.duration),color=Color.Gray,fontSize=11.sp)
    }
}

@Composable
private fun MiniPlayer(song:Song,playing:Boolean,position:Long,duration:Long,onToggle:()->Unit,onNext:()->Unit,onPrev:()->Unit,onSeek:(Long)->Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=10.dp).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(Color(0xFF303A27),Color(0xFF202329)))).padding(horizontal=14.dp,vertical=10.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF424B37)),contentAlignment=Alignment.Center){Icon(Icons.Default.Album,null,tint=Color(0xFFB7F36B))}
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)){Text(song.title,color=Color.White,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Bold,fontSize=13.sp);Text(song.artist,color=Color.LightGray,maxLines=1,fontSize=11.sp)}
            IconButton(onClick=onPrev){Icon(Icons.Default.SkipPrevious,null,tint=Color.White)}
            IconButton(onClick=onToggle){Icon(if(playing)Icons.Default.PauseCircleFilled else Icons.Default.PlayCircleFilled,null,tint=Color(0xFFB7F36B),modifier=Modifier.size(32.dp))}
            IconButton(onClick=onNext){Icon(Icons.Default.SkipNext,null,tint=Color.White)}
        }
        Slider(value=if(duration>0)position.coerceIn(0,duration).toFloat()else 0f,onValueChange={onSeek(it.toLong())},valueRange=0f..duration.coerceAtLeast(1).toFloat(),modifier=Modifier.height(22.dp),colors=SliderDefaults.colors(thumbColor=Color(0xFFB7F36B),activeTrackColor=Color(0xFFB7F36B)))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(time(position),color=Color.LightGray,fontSize=10.sp);Text(time(duration),color=Color.LightGray,fontSize=10.sp)}
    }
}
private fun audioPermission()=if(Build.VERSION.SDK_INT>=33)Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
private fun time(ms:Long):String {val sec=(ms/1000).coerceAtLeast(0);return String.format(Locale.US,"%d:%02d",sec/60,sec%60)}
