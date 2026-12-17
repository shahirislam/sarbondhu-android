# Fertilizer and dealer photos — design

## Why

Farmers recognise fertilizers by the look of the bag, and dealers by their face, much more
easily than by reading a product or shop name. The app today shows a placeholder leaf for every
fertilizer and a placeholder person for every shop.

## Goals

- Each fertilizer can have a photo of its real bag. Farmers see it on the home grid and as a
  large photo at the top of the fertilizer page.
- Each dealer can have a face photo. Farmers see it, round, on every shop card of the
  fertilizer page (next to shop name, stock and call button).
- Admin adds/replaces/removes fertilizer photos (fertilizer form) and dealer photos (dealer form).
- A dealer adds/replaces/removes their own photo (Profile tab). Newest upload wins.
- Admin fertilizer and dealer lists show small photos so missing ones are easy to spot.
- Dealer profile shows the dealer's own photo.

## Non-goals

- No Cloudinary or any paid image service (owner decision: too costly).
- No photo galleries, multiple photos per item, cropping UI, or approval of dealer photos.
- No change to who can see what; photos are public like the rest of the farmer data.

## Anti-goals

- A missing photo must never look broken: the current icon stays as the fallback.
- Uploads must not be slow on a weak connection, and must not ask users for permissions.
- Redeploying the backend must never delete uploaded photos.

## Approaches considered

1. **Cloudinary (already in the backend)** — rejected by the owner on cost.
2. **Save files in a public folder on the VPS, served by nginx** — chosen. Free, the VPS has
   376 GB free, nginx serves static files fast and cached through Cloudflare.
3. **Store images inside MongoDB** — rejected: bloats the Atlas database (which has size
   limits), and every image request would go through Node.

## Design

### Backend

- `upload.service.js` keeps its two functions (`uploadImageBuffer`, `deleteImage`) and the
  same `{ publicId, secureUrl }` result, but writes to disk instead of Cloudinary, so the rest
  of the backend is unchanged.
  - Folder from env `UPLOAD_DIR` (default `./public/uploads` for local dev; on the server
    `/var/www/sarbondhu-uploads`, outside the code folder so redeploys can't wipe it).
  - File name: random UUID + extension from the file's real content (JPEG/PNG/WEBP magic bytes),
    never from the uploaded name. Anything else is rejected with 400.
  - `publicId` = path relative to the upload folder (e.g. `fertilizers/<id>/<uuid>.jpg`);
    `secureUrl` = `/uploads/<publicId>` (relative, so it works on any domain).
  - `deleteImage` removes the file; a missing file is not an error. Paths that would escape the
    upload folder are refused.
- Express also serves `/uploads` from `UPLOAD_DIR` (for local dev and tests); in production
  nginx serves `/uploads/` directly from the folder, with long cache headers and `nosniff`.
- New admin routes: `POST /admin/dealers/:id/photo` (field `profilePicture`) and
  `DELETE /admin/dealers/:id/photo`, reusing the dealer profile-picture logic.
- Farmer endpoints that list shops for a fertilizer include each dealer's `profilePicture`.
  Admin dealer list/detail and dealer own-profile responses include it too.
- Existing dealer self-upload routes (`/dealer/profile/picture`) and admin fertilizer image
  routes stay as they are (now backed by disk).
- 5 MB limit stays.

### App

- Glide loads and caches images. Image URLs starting with `/` are resolved against the API
  host (`https://sarbondhu.tmgcompetitions.co.uk`); absolute URLs are used as is.
- Picking a photo: tapping the photo box offers Camera or Gallery. Gallery uses the Android
  photo picker; Camera uses the system camera app writing to an app-private file (FileProvider).
  Neither needs a permission.
- Before upload the app shrinks the photo to at most 1200 px on the long side and JPEG quality
  ~85 (respecting EXIF rotation), so uploads are well under 1 MB.
- Upload happens right after picking (for an existing item) or right after the item is first
  saved (for a new fertilizer/dealer). A "remove photo" option is shown when a photo exists.
- Errors (too big, wrong type, no network) show a Bangla message; the form stays usable.
- Fallback icons stay where there is no photo.
- Release becomes version 1.1 (versionCode 2).

## Left to the builder

- Exact layout sizes of photo boxes and thumbnails, following the existing look.
- Bangla wording of the new labels and messages.
- Test structure, following the existing backend (node:test + supertest) and app
  (JUnit + MockWebServer) patterns.

## Rollout

Deploy backend (create upload folder, add nginx `/uploads/` location, set `UPLOAD_DIR`),
then test on the emulator end to end, then build the 1.1 release APK.
