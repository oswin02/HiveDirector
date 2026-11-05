# 0052 – A Shared Google Maps Short Link Is Looked Up With One Request

Date: 2026-11-05. Status: accepted. Amends [ADR 0051](0051-no-map-position-from-gps-and-other-apps.md).

## Context
[ADR 0051](0051-no-map-position-from-gps-and-other-apps.md) let a place shared from a map app work only when the shared text holds the coordinates, and sent the beekeeper to "copy the coordinates" for a short link. The owner tried it on the phone: Google Maps shares an address and a short link (`https://maps.app.goo.gl/…`), never the coordinates, so sharing from the map app most beekeepers use does not work. A request to such a link answers with a redirect to the long Google Maps address, and that address holds the coordinates (`!3d…!4d…`), which the app already reads.

## Decision
- When a shared text holds a link of Google Maps' shortener (`https://maps.app.goo.gl/…` or `https://goo.gl/maps/…`) and no coordinates, the app asks that address where it leads and reads the coordinates from the address it is sent to (AL-05).
- It does so only when the text is shared to the app, never in the background, and reads only the redirects, not the page: at most five redirects, a time limit of 10 seconds for each, no cookies, no data about the beekeeper or the records, only a plain `User-Agent` naming the app.
- It follows a redirect only to the shortener and to Google's own map and consent addresses, never to any other host.
- A first step that answers without a redirect is asked once more after two seconds, because a short link just made may not be known yet. No connection is not asked again.
- Without a connection, or when the answer holds no position, the message with the way to copy the coordinates stays (AL-04, AL-05). Every look-up that ends without a position is written to the error log with its reason, e.g. "answered HTTP 404 at step 1, twice" or "no connection at step 1 (UnknownHostException)", never with the link or an address of a place (ER-01, ER-02).
- Nothing else in the app goes on the internet. There is still no map.

## Alternatives
- **Keep copying coordinates only (ADR 0051):** fully offline, but sharing from Google Maps does not work, which the owner expects to work. Rejected.
- **Android's `Geocoder` with the address in the shared text:** also needs the network, goes through Google Play services, and an address gives a street, not the pin of the place. Rejected.
- **Google Places or Geocoding API:** needs an API key and billing. Rejected as in ADR 0044.
- **Open the link in the browser or Google Maps and take the coordinates from there:** Android gives no way to read them back. Not possible.

## Consequences
- The app goes on the internet for the first time, for one request per shared short link, only on the beekeeper's action. Google sees the phone's internet address and the short link, as it does when the link is opened in Google Maps. The privacy note, the privacy policy and the Play Console answers say so (AL-14).
- The app declares the internet permission itself (ML Kit already adds it).
- If Google changes what the shortener answers, only the message with the copy instructions is left; the fallback of ADR 0051 stays.
- The hosts the app talks to are a short list in one place in the code.
