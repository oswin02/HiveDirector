# Sync and Backup

The app works completely on your phone and needs no connection. With **Sync** you keep several phones at the same state and back up your data outside the phone. It is optional.

## Setting up the sync

1. Open **More** → **Sync**.
2. Tap **Choose folder** and choose a folder in Android's dialog, for example in Google Drive or Nextcloud. You do the same on every further phone with the same folder. You need no account with HiveDirector.
3. From now on the app syncs by itself.

<!-- screen: Sync -->

![The sync](../../screenshots/en/phone/13-sync.png)

The page shows the **Folder**, the **Last sync** and the **Status**: **Ready**, **Syncing…** or **Error**. With **Sync now** you start it by hand, with **Choose another folder** you change, with **Disconnect folder** you end it.

The app syncs when you open it, five seconds after the last change and by hand on request. Photos and receipts lie as **Attachments** next to the sync file in the folder.

**Which photos and receipts load by themselves:** on the sync screen, under **Load photos and receipts by themselves**, choose **This and last season** (default), **Last 3 years** or **All**. Older photos and receipts show "Tap to load"; tap one to load it from the folder. A file you loaded stays on the phone. The sync screen counts the ones that wait for a tap. The choice applies to this phone only.

> **Warning:** Without a sync folder your data is lost with the phone if it breaks, also photos and receipts, and when you uninstall the app. Android also backs up entries and settings in your Google account, but not the sync folder. After changing phones you choose the folder again.

## When things fit together or not

If you changed the same thing on two phones, the app keeps the newer change and tells you under **Notices from the last sync**. Such notices stay until the next sync replaces them. As long as there are unread ones, "More" shows a dot.

If two phones save almost at the same time, some storage apps make a copy of the sync file in the folder, for example `hivedirector-bees (1).json.gz`. At the next sync the app reads such copies too and merges them like the file itself. Under **Notices from the last sync** you see how many copies were merged. A copy that is damaged or needs a newer app is left out and reported there; the sync carries on. On the **Sync** screen, **Delete merged copies** then appears with the number. When you tap it, the app asks and says how many files will be deleted from the folder; only **Delete** starts it. A copy that changed after it was merged stays. The app never deletes a file in the folder on its own.

Typical notices:

- **Deleted and changed afterwards:** The item stays.
- **Changed on two devices at the same time:** Only one change was taken over.
- **Two open placements or overlapping placements:** Check them at the colony and end one.
- **Not synced for more than 180 days:** Data may be missing. Items that were deleted on other devices meanwhile are removed from this phone too; what you changed on this phone in the meantime stays.
- **The date of this phone seems wrong:** The phone's date lies before the last sync of another device. Check the date and time in the phone's settings.

If the app shows **Connection lost**, Android withdrew access to the folder or the folder was moved. Choose the folder again. Your data on the phone stays unchanged. If the sync file is damaged or comes from a newer app, the app writes nothing into it and shows a message.

A change counts as synced only once it is in the sync file. If a sync stops before, for example because the folder could not be written, your change stays on the phone and the next sync writes it. If the app shows **Sync interrupted**, an unexpected error stopped the sync; your changes stay on the phone, the next sync tries again, and the **Error report** names the cause.

If the sync file is damaged, **Rebuild sync file** appears on the **Sync** screen. When you tap it, the app asks first; after **Rebuild sync file** it replaces the damaged file with a new one holding the data of this phone. The other phones add their data at their next sync. The app writes the sync file under a temporary name first and renames it when it is complete, so a write that is cut off does not damage the file.

## Further folders for Business

For the area Business there are folders of their own, so that only those who get the folder in the storage app can read it:

- **Connect business folder:** for bookings, customers, products and sales. Every phone with this folder sees everything.
- **Connect person folder:** for the working hours and trips of one person. First choose **This is me** under **More** → **People**.

<!-- screen: Sync folders -->

By disconnecting the business folder you remove the business data from this phone, the folder keeps it. A phone that is never disconnected keeps the last state. As long as business entries on this phone are not in the folder yet, the app removes nothing and keeps the folder connected: tap **Sync now** and disconnect again.

When you disconnect a person folder and remove the entries of the other persons, the entries that are not in a person folder yet stay on the phone; the app says how many.

## Android backup and a new phone

Android backs up entries and settings in your Google account if you have not switched the backup off in Android's settings. A new phone gets them back, but not the sync folder and not the state of the sync. You choose the folder again, and the phone counts as a new device.

Android does not back up photos and receipts. They come back from the sync folder as soon as you have connected it again; until then they show "Loading". When the database becomes very large (after some years in a large operation), the **Sync** page shows a notice: Android's backup may then no longer carry your entries, and the sync folder is your backup. Connect it if you have not done so yet.
