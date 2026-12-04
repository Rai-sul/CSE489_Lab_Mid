PROJECT OVERVIEW
Smart Geo-Tagged Landmarks an Android app that shows landmarks from the faculty API on a map and in a list, lets the user "visit" them and works offline.

FEATURES IMPLEMENTED
- 4 bottom tabs: Map, Landmarks, Activity, Add/View
- Map (OpenStreetMap/osmdroid) centered on Bangladesh; marker color = score (red low -> green high); tap = title + score + visits
- Landmarks list with image, title, score; sort by score; filter by minimum score; soft delete (with confirm)
- Visit: reads GPS, queues the visit, WorkManager sends it and polls until the distance is ready
- Activity: visit history with landmark name, time, distance/status
- Add landmark: title, GPS auto-filled, optional image (multipart upload, max 2 MB)
- Toasts/Snackbars for success, dialogs for errors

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
