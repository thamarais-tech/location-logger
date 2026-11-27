# location-logger

**Requirements: 
1. Signup and Login (with switch user option like Gmail). 
2. Background location data to be saved every 15 minutes and displayed in Recycler View. 
3. Clicking on any Recycler View item should show a custom info window in Google Map View 
location. 
4. In the google map, add a Playback button. Clicking that button should animate location history 
playback which was saved in the database for the logged in user. 
 
Programming Language: Kotlin 
Database: Realm **

Drive link for apk and video reference : https://drive.google.com/drive/folders/1Dn_pSBwvVUlPoiqDDfz8xAD3U4rRMj2G?usp=sharing
***** Map key removed from project *****

Architecture

Kotlin, MVVM, Realm for local storage, Google Maps SDK.
Activities: Signup, Login, Main (RecyclerView), Map.

1. Signup, Login and Switch User

Realm User model (email as primary key, password stored as a hash, never plain text).
Keep a list of previously logged-in accounts. A Gmail-style switcher is a bottom sheet or dialog listing them, plus an "Add another account" option.
Store the active user's email in SharedPreferences. Every location query filters by it.

2. Background location every 15 minutes

Use WorkManager with PeriodicWorkRequest (15 minutes is its minimum interval) and a FusedLocationProviderClient call inside the worker.
Permissions: ACCESS_FINE_LOCATION, ACCESS_BACKGROUND_LOCATION (a separate prompt on Android 10+), and POST_NOTIFICATIONS if you use a foreground service.
Realm LocationEntry: id, userEmail, lat, lng, timestamp, optional address from Geocoder.
The RecyclerView observes a Realm query (findAllAsync with a change listener), so new entries appear live.

3. Item click leads to a custom info window

Pass the entry id to the Map screen, then add a marker and call showInfoWindow().
Implement GoogleMap.InfoWindowAdapter.getInfoContents with a custom layout showing time, coordinates and address.

4. Playback button

Query the user's entries sorted by timestamp.
Animate a marker along the points with ValueAnimator, interpolating lat/lng between consecutive points. Draw a growing Polyline and move the camera with animateCamera.
Disable the button during playback, or turn it into Stop.

Gotchas reviewers look for

Handle the background-permission flow and Doze/battery optimisation.
Don't block the main thread with Realm writes.
Handle an empty history on playback.
Clean the Maps API key out of anything you commit.
