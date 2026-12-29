package app.local.music

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Session-local state and requests; playback survives activity recreation. */
internal class MusicScreenState {
    private val transport = MusicTransport<Track> { it.uri }
    var selected by mutableStateOf<Track?>(null)
        private set
    var ready by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var entries by mutableStateOf(transport.entries)
        private set
    var mode by mutableStateOf(PlaybackMode.NEXT)
        private set
    var shuffle by mutableStateOf(false)
        private set
    var stopAfterTrack by mutableStateOf(false)
        private set
    var autoPlay by mutableStateOf(false)
        private set
    var showQueue by mutableStateOf(false)
        private set
    var showPlayer by mutableStateOf(false)
        private set
    var trackActions by mutableStateOf<Track?>(null)
        private set
    var addedNotice by mutableIntStateOf(0)
        private set

    val handlesBack: Boolean get() = trackActions != null || showQueue || showPlayer

    fun select(track: Track, ended: Boolean) = transport.select(track, selected, ready, playing, ended)
    fun toggle(ended: Boolean) = transport.toggle(playing, ended)
    fun previous(tracks: List<Track>, position: Long) = transport.previous(selected, ready, tracks, position, shuffle)

    fun advance(tracks: List<Track>, manual: Boolean): TransportCommand<Track> {
        if (!manual && stopAfterTrack) {
            clearStopAfterTrack()
            return TransportCommand.Pause
        }
        val command = transport.advance(selected, ready, tracks, mode, shuffle, manual)
        entries = transport.entries
        return command
    }

    fun requestLoad(track: Track) {
        clearStopAfterTrack()
        ready = false
        autoPlay = true
        selected = track
    }

    fun cancelAutoPlay() { autoPlay = false }
    fun prepared() { ready = true }
    fun playbackChanged(playing: Boolean) { this.playing = playing }
    fun report(message: String?) { this.message = message }
    fun changeMode(mode: PlaybackMode) { this.mode = mode }
    fun toggleShuffle() { shuffle = !shuffle }
    fun toggleStopAfterTrack() { stopAfterTrack = !stopAfterTrack }
    fun clearStopAfterTrack() { stopAfterTrack = false }
    fun changeQueueVisibility(visible: Boolean) { showQueue = visible }
    fun changePlayerVisibility(visible: Boolean) { showPlayer = visible }
    fun changeTrackActions(track: Track?) { trackActions = track }
    fun dismissNotice() { addedNotice = 0 }

    fun back() {
        when {
            trackActions != null -> changeTrackActions(null)
            showQueue -> changeQueueVisibility(false)
            else -> changePlayerVisibility(false)
        }
    }

    fun enqueue(track: Track) {
        transport.enqueue(track)
        entries = transport.entries
        addedNotice++
    }

    fun move(id: Int, rows: Int) {
        transport.move(id, rows)
        entries = transport.entries
    }
}
