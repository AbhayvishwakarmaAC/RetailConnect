// Shared map picker for every form containing latitude/longitude inputs.
var locationMap, locationMarker;
function setCoordinates(lat, lon) {
  var latInput = document.getElementById('latitude');
  var lonInput = document.getElementById('longitude');
  if (latInput) latInput.value = Number(lat).toFixed(6);
  if (lonInput) lonInput.value = Number(lon).toFixed(6);
  if (locationMap) {
    var point = [Number(lat), Number(lon)];
    locationMarker.setLatLng(point);
    locationMap.setView(point, Math.max(locationMap.getZoom(), 15));
  }
}
function useMyLocation() {
  var msg = document.getElementById('geo-msg');
  if (!navigator.geolocation) { if (msg) msg.textContent = 'GPS is not available. Select a point on the map.'; return; }
  if (msg) msg.textContent = 'Waiting for location permission…';
  navigator.geolocation.getCurrentPosition(function (p) {
    setCoordinates(p.coords.latitude, p.coords.longitude);
    if (msg) msg.textContent = 'Location selected. Save the form to continue.';
  }, function () { if (msg) msg.textContent = 'Could not get GPS location. Select a point on the map.'; }, { enableHighAccuracy: true, timeout: 12000 });
}
document.addEventListener('DOMContentLoaded', function () {
  var mapElement = document.getElementById('location-map');
  if (!mapElement || typeof L === 'undefined') return;
  var lat = parseFloat(document.getElementById('latitude')?.value);
  var lon = parseFloat(document.getElementById('longitude')?.value);
  var valid = Number.isFinite(lat) && Number.isFinite(lon);
  var start = valid ? [lat, lon] : [19.0760, 72.8777]; // Mumbai default view only; user must choose/save their point.
  locationMap = L.map(mapElement).setView(start, valid ? 15 : 10);
  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19, attribution: '&copy; OpenStreetMap contributors' }).addTo(locationMap);
  locationMarker = L.marker(start, { draggable: true }).addTo(locationMap);
  locationMarker.on('dragend', function (e) { var p = e.target.getLatLng(); setCoordinates(p.lat, p.lng); });
  locationMap.on('click', function (e) { setCoordinates(e.latlng.lat, e.latlng.lng); });
  setTimeout(function () { locationMap.invalidateSize(); }, 150);
});
