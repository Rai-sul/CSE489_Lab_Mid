PROJECT OVERVIEW
Smart Geo-Tagged Landmarks an Android app that shows landmarks from the faculty API on a map and in a list, lets the user "visit" them and works offline.

FEATURES IMPLEMENTED
    1. 4 bottom tabs: Map, Landmarks, Activity, Add/View
    2. Map (OpenStreetMap/osmdroid) centered on Bangladesh; marker color = score (red low -> green high); tap = title + score + visits
    3. Landmarks list with image, title, score; sort by score; filter by minimum score; soft delete (with confirm)
    4. Visit: reads GPS, queues the visit, WorkManager sends it and polls until the distance is ready
    5. Activity: visit history with landmark name, time, distance/status
    6. Add landmark: title, GPS auto-filled, optional image (multipart upload, max 2 MB)
    7. Toasts/Snackbars for success, dialogs for errors

API USAGE
Retrofit + OkHttp. An interceptor adds ?key=API_KEY to every request.
get_landmarks, visit_landmark (JSON), get_job_status, create_landmark (multipart/form-data), delete_landmark.

OFFLINE STRATEGY
Room database is the single source of truth. Landmarks from the server are saved to Room and the UI only reads Room,
so saved data shows when offline. Every visit is saved in Room first (status QUEUED). One WorkManager worker
(network-required, exponential backoff) sends QUEUED visits, then polls get_job_status for PENDING ones until DONE/FAILED.
Because the queue lives in Room and WorkManager, it survives app restarts.

ARCHITECTURE
UI (Compose screens) -> MainViewModel -> Repo / Room (AppDao) + Retrofit (Api); VisitWorker writes into Room, UI observes Room.

CHALLENGES FACED

    1. The Run button was disabled and only "Edit configuration" was available. The cause was that I had opened the
       parent folder instead of the folder that contains settings.gradle.kts, so Gradle never recognised an Android project.
       Fix: closed it, opened the correct project folder, and let Gradle sync.

    2. Map tiles blocked by OpenStreetMap (HTTP 403 "Access blocked").
       The map showed a tile usage policy error because the app identified itself with a generic User-Agent.

    3. The app showed "Offline - showing saved data" even though the emulator had internet (map tiles were loading).
        Found a SocketTimeoutException when connecting to labs.anontech.info.