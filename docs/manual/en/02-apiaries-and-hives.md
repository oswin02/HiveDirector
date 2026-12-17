# Apiaries and Hives

An **apiary** is the place where your hives stand. A **hive** is the box in which a colony lives. The app keeps track of which colony was in which hive and at which apiary and when, also when hives move.

## The apiaries

Under **Bees** → **Apiaries** you see all apiaries with their location, the number of active colonies, the overdue inspections and the running withdrawal periods. Tapping an apiary shows its colonies.

<!-- screen: Apiary overview / edit -->

![The apiaries](../../screenshots/en/phone/2-apiaries.png)

### Adding an apiary

1. Open **Bees** → **Apiaries** and tap **+** (**Add apiary**).
2. Enter the **Name**.
3. Enter the **Location**. When you stand at the apiary, **Use current position** takes the coordinates from the phone. If you have the place in a map app, copy the coordinates and tap **Paste coordinates**.
4. Tap **Save**.

> **Tip:** If you share a place from your map app with HiveDirector, the app offers to make a new apiary of it or to give the place to an existing apiary. It is only saved with **Save**.

<!-- screen: Choose apiary for a shared position -->

### Choosing the position on the map

<!-- screen: Position on the map -->

1. Edit the apiary and tap the map symbol in the title bar (**Choose on map**). The map starts at the apiary, else at the phone's last known position if you already allowed the location, else on South Tyrol.
2. Tap the map. A dot marks the spot, and the coordinates stand below. Another tap moves it.
3. Tap **Use this position** and then **Save** in the form. **Cancel** leaves the coordinates as they were.

Zoom with two fingers or with **+** and **−**. When you turn the map, the north arrow turns it back.

### All apiaries on one map

<!-- screen: Map of the apiaries -->

1. Open **Bees** → **Apiaries** and tap the map symbol in the title bar (**Map**).
2. Every apiary with coordinates shows its name and the number of active colonies. When an inspection is overdue or a task of the apiary or of one of its colonies is open, the marker is a diamond with **!**. Apiaries close together merge into a ring with their number; a tap on it zooms in.
3. A tap on an apiary shows a short card with **Open colonies** and **Navigate**.

Apiaries without coordinates are listed below the map under **No position**.

### Map data and connection

Before the first map the app explains that the map images come from the server of OpenStreetMap; **Show the map** continues. The server sees the area shown and the internet address of the phone, not the position of the phone. Images are loaded only while the map is open. Without a connection a note says that the map is unavailable; the markers stay, and **Use this position** still works. You can delete the cache in the settings.

When an apiary has coordinates, **Navigate** starts the map app.

When you open an apiary from the overview, swipe to the left for the next apiary and to the right for the previous one, in the order of the overview. After the last apiary there is no further one. Each apiary shows its own colonies, tasks and contact. While you have colonies selected the page does not swipe, and neither does an apiary you opened from a contact.

### Choosing the apiary nearby

Wherever you choose an apiary, the **Apiary nearby** symbol sits next to the choice, for example when you create a colony, and in events, tasks, trips and the filters of the lists. One tap takes the phone's position and chooses the nearest apiary that is at most 500 m away. In the list of apiaries, the symbol in the title bar opens the colonies of that apiary directly.

The first time, the app explains why it needs the location. The position is taken only when you tap and is not stored. When no apiary is nearby, a message says so and the choice stays as it was. Apiaries without coordinates are not found; enter their position when you edit them.

### The owner of the land

For each apiary you can store a **Contact**, for example the owner of the land. When editing, choose **Choose contact**, create a new one or choose **Remove contact**. From the list of apiaries, the menu shows the **Contacts**.

<!-- screen: Contacts -->

The page of a contact shows name, number, notes and its apiaries. You can call or copy the number. **From phone contacts** helps when creating one. If another contact has the same number, the app warns you.

<!-- screen: Contact page -->
<!-- screen: Contact edit -->

## The hives

You find all hives under **More** → **Hives**. The list shows the status and the colony that currently lives in each. You can search and filter by apiary and type.

<!-- screen: Hive list -->

![The page of a hive](../../screenshots/en/phone/5-hive-detail.png)

### Adding a hive

1. Open **More** → **Hives** and tap **+** (**Add hive**).
2. Enter the **Number**. It must be unique. A **Name** is optional.
3. Choose the **Type** (for example Dadant or nucleus box) or leave it empty.
4. Choose the apiary where the hive stands. This is only possible when adding; later you migrate the hive.
5. **Save**.

<!-- screen: Hive edit -->

### The page of a hive

The page shows where the hive stands, which colony lives in it and which colonies were in it before (**Placement history**). The latest three entries are at the top, **Show all** shows the rest.

<!-- screen: Hive detail -->

If the hive is a mating nuc of a running rearing series, its page also names the series, and a tap opens it (extended view).

If the hive is empty, **Put in colony** puts a new colony in it, or an existing colony that has no hive yet.

<!-- screen: Put in colony -->

### Moving hives to another apiary

When an apiary moves, or you take hives to another place, you use **Migrate**. You find it at the apiary for all its hives, at selected colonies and on the page of a hive.

1. Choose the **Target apiary**. If part of the hives came from there on one day, the app proposes **Back to …**. You can also create a **New apiary** by name.
2. Check the date. It is today and never in the future.
3. Confirm. The app shows how many hives moved where.

<!-- screen: Migrate -->

![Migrating hives](../../screenshots/en/phone/17-migrate.png)

### Move hives here by scan

With **Move hives here by scan** you fill an apiary hive by hive with the camera, for example when you set up your operation or move hives to a new apiary.

1. Open the apiary the hives come to.
2. Tap the menu at the top right and choose **Move hives here by scan**.
3. Scan one label after the other. Each scan takes effect at once and the phone vibrates briefly and beeps:
   - A hive of another apiary moves here with its colony from today.
   - A new label that has no hive yet becomes a hive with a new colony at this apiary, with the hive type of the label.
4. At the bottom you see how many hives moved here and how many were created.
5. Tap **Done**. The app shows a summary; **OK** takes you back to the colony list of the apiary.

A hive that already stands at this apiary, a deleted hive or a number that is already taken shows a notice. Then you go on scanning.

> **Tip:** If you scanned a hive by mistake, bring it back with **Migrate**. A hive created by mistake is deleted in its details.

<!-- screen: Move hives here by scan -->

## Hive types

Under **More** → **Settings** → **Hive types** you decide which types exist in your operation: name, label colour, whether honey is removed from this hive, and the weight of a full honey comb. The predefined types can be reset, own types can be added and deleted as long as no hive has them.

<!-- screen: Hive types -->
