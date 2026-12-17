# Colonies

The **colony** is the centre of the app. Inspections, treatments, harvest and tasks hang on a colony, and the app remembers in which hive and at which apiary it was when.

## The list of colonies

Under **Bees** → **Colonies** you see all colonies, grouped by apiary and sorted by hive number. Each card shows the queen badge, the latest inspection, the strength and hints: a running withdrawal period or an overdue inspection.

- **Active** and **All** filter by the status of the colony.
- The search field searches by name and number, the field **Apiary** narrows it to one apiary.
- The **+** adds a new colony.

<!-- screen: Colony list -->

![The list of colonies](../../screenshots/en/phone/6-colonies.png)

If you open the colonies of an apiary, you also see "n of m inspected today" and the filter **Open today**. It shows you which colonies you have not visited yet today.

### Several colonies at once

At an apiary you can select colonies: press a colony for a while and tap more, or use **All active** and **Select by scan** in the menu. For the selected colonies there are then **Treat**, **Task**, **Template** and **Migrate**.

- **Treat** records the same treatment for all. The withdrawal period stays empty, you enter it.
- **Task** adds the same task for all colonies.
- **Template** applies a template to all (see "Inspections").
- At the end the app shows an overview of how many entries were made.

<!-- screen: Treat colonies -->
<!-- screen: Task for colonies -->

## Adding a colony

1. In the list, tap the **+** (**Add colony**).
2. The **Name** is optional. Without a name, the app shows the colony under its hive number.
3. Choose the **Hive** or leave it empty (**No hive**). If you like, scan the label of the hive with the scanner symbol.
4. Choose the **Origin** (Swarm, Split, Purchased, Package, Other) and enter notes.
5. Tap **Save**.

<!-- screen: Colony edit -->

> **Tip:** If you want to make a new colony from an existing one (split, swarm, purchase), use **Colony formation** in the area **Breeding**. It records mother colony, combs and queen in one step. See "Queens and breeding".

## The page of a colony

The page is ordered by what you need most often:

1. **At the top** are the queen badge, the name, the hive, the apiary and the status, below them a running withdrawal period.
2. **The actions:** **Record inspection** as the large button, below it **Combs and boxes** and **Treatment**, below them **Feeding** and **Task**, and below them **Removal** (not for hive types without removals, such as a nucleus box). Below them you see the **Honey supers** and **Drone frames** in the colony, what the colony was fed this year, when the next inspection is due, and your quick actions.
3. **Open tasks** of the colony.
4. **Recent:** the latest five entries at the colony in one list, newest first: inspections, combs and boxes, feedings, treatments, removals, harvest and hive changes; inspections and treatments with apiary and person. Tapping one opens it.
5. **The facts** of the colony: hive, origin, interval and notes.
6. **Further down** the rarer parts: the honey harvest, the queen, Varroa tests, assessment, yield, the traits of the year, colony formation (with the rearing series of the queen cell, extended view) and the latest hives.
7. **At the very bottom** **Move**, **Form colony** and **Edit**.

<!-- screen: Colony detail -->

![The page of a colony](../../screenshots/en/phone/7-colony-detail.png)

> **Tip:** When you scan a hive, the page of its colony opens and **Record inspection** is the first button. This takes you from the label to the entry in two steps.

### Swiping to the next colony

When you open a colony from the list, swipe the page to the left to see the next colony and to the right to see the previous one. You go through the colonies of the list you came from, in its order: from the colonies of an apiary only those of that apiary, from **Colonies** all of them, grouped by apiary. The filter **Active** or **All** and the filter by apiary count as they were when you tapped; the search text does not. After the last colony of the list there is no further one. Each colony shows its own page from the top, and one step back leads to the list. A colony you open in another way, for example by scanning or from the due items, is shown alone and does not swipe.

### The history

With **Show all** below **Recent** you open the **History**: all inspections, combs and boxes, feedings, treatments, honey removals, harvest entries and hive changes of the colony in one list, newest first and grouped by year. Tapping an inspection, an entry of combs and boxes, a feeding or a treatment opens it for editing.

<!-- screen: Colony history -->

![The history of a colony](../../screenshots/en/phone/18-colony-history.png)

### Combs and boxes

As on a hive card, you note what you gave to the colony or took from it, also without an inspection, for example when you put on a honey super:

1. On the page of the colony tap **Combs and boxes**.
2. The **Date** is today.
3. At **Combs**, **Foundation**, **Brood combs**, **Food combs**, **Drone frames** or **Honey supers** tap **+** for each piece given and **−** for each piece taken. Putting on a honey super is one tap on **+** at **Honey supers**, taking it off one tap on **−**.
4. If you cut the drone brood out of the drone frame, switch on **Drone brood cut**.
5. When you hang in a drone frame or cut drone brood, the app offers **Remind me to cut drone brood**, with **In days** 7. The app then creates the task **Cut drone brood** for the colony. If you do not want it, switch it off.
6. Tap **Save**. What stays at 0 is not saved.

<!-- screen: Combs and boxes -->

The page of the colony then shows the **Honey supers** and **Drone frames** in the colony, for example "Honey supers: 2". The app adds up all entries for this. The history shows the entry briefly, for example "+1 honey supers · +2 foundation".

> **Tip:** When you move brood combs from one colony to another, enter **−** at the one and **+** at the other. For a split, use the colony formation instead (see "Queens and breeding").

### Feeding

You note what you fed to a colony, also without an inspection:

1. On the page of the colony tap **Feeding**.
2. The **Date** is today.
3. Choose the **Feed**: sugar syrup 1:1, sugar syrup 3:2, invert syrup, fondant, honey, pollen substitute or other. The unit follows from the feed: litres for syrups, kilograms for fondant, honey and pollen substitute. Only for **Other** you choose litres or kilograms yourself.
4. If you like, enter the **Product**, for example the brand, and the **Amount**. The amount may have two decimals, for example 2.5.
5. If you want to feed again, switch on **Remind me to feed again** and enter **In days**. The app then creates the task **Feed again** for the colony.
6. Tap **Save**.

<!-- screen: Feeding -->

A feeding does not move the next inspection. The page of the colony shows what the colony was fed this year, for example "Fed in 2026: 18 l · 2.5 kg". A tap on it opens the list of **Feedings**, newest first and grouped by year. Each year shows the sum per feed, for example "Sugar syrup 3:2: 15 l".

<!-- screen: Feedings -->

> **Tip:** Many colonies get the same feed? Make a template of the kind **Feeding** (see "Tasks and due items") and apply it to the selected colonies at the apiary or by scanning hive after hive.

### Moving a colony

If a colony moves into another hive, choose **Move**, the new (free) hive and the date. The old hive is free afterwards. Here too you can scan the label of the hive.

<!-- screen: Move colony -->

### Changing the status

If a colony dies, is sold or merged, you set the **Status** when editing: **Dead**, **Sold**, **Merged** or **Absconded**. The colony leaves its hive and gets no inspection dates any more, but stays in the app with its whole history.

### Deleting a colony

**Delete** removes the colony together with placements, inspections, combs and boxes, treatments and tasks. Harvest entries stay as they are. The app asks first. If you only no longer need the colony as active, the status is the better choice, because it keeps the history.
