package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import java.util.UUID

/** Raw form values of a [Template] (TP-01). Uniqueness of the name and the fixed kind are checked by the repository. */
data class TemplateInput(
    val name: String? = null,
    val quickAction: Boolean = false,
    val content: TemplateContentInput,
) {
    fun toEntity(meta: RecordMeta, position: Int): Validated<Template> = validate {
        val name = required(normalizeText(name), ValidationError.NAME_MISSING)
        check((normalizeText(this@TemplateInput.name)?.length ?: 0) <= Template.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        val content = accept(content.toContent())
        thenBuild { Template(meta = meta, name = name.value, position = position, quickAction = quickAction, content = content.value) }
    }

    companion object {
        /** The form of a saved template. */
        fun of(template: Template): TemplateInput = TemplateInput(
            name = template.name,
            quickAction = template.quickAction,
            content = when (val c = template.content) {
                is TemplateContent.Treatment -> TreatmentTemplateInput(c.product, c.dose, c.lengthDays, c.withdrawalDays, c.notes)
                is TemplateContent.Task -> TaskTemplateInput(c.title, c.dueInDays, c.personId, c.notes)
                is TemplateContent.Inspection -> InspectionTemplateInput(
                    c.strength?.value, c.broodFrames, c.eggsSeen, c.openBroodSeen, c.cappedBroodSeen, c.queenSeen, c.queenCells,
                    c.queenlessSuspected, c.foodStores?.value, c.notes, c.gentleness?.halves, c.calmness?.halves, c.swarmTendency?.halves,
                )
                is TemplateContent.Feeding -> FeedingTemplateInput(c.feed, c.unit, c.product, c.amountMilli, c.notes)
            },
        )
    }
}

/** Raw form values of the fields of one kind. */
sealed interface TemplateContentInput {
    fun toContent(): Validated<TemplateContent>
}

/** TP-02. The withdrawal days start empty and are never pre-filled (RM-11, ADR 0043). */
data class TreatmentTemplateInput(
    val product: String? = null,
    val dose: String? = null,
    val lengthDays: Int? = null,
    val withdrawalDays: Int? = null,
    val notes: String? = null,
) : TemplateContentInput {
    override fun toContent(): Validated<TemplateContent> = validate {
        val product = required(normalizeText(product), ValidationError.PRODUCT_MISSING)
        check(lengthDays.isEmptyOrIn(Template.LENGTH_DAYS), ValidationError.LENGTH_DAYS_OUT_OF_RANGE)
        check(withdrawalDays == null || withdrawalDays >= 0, ValidationError.WITHDRAWAL_DAYS_NEGATIVE)
        thenBuild { TemplateContent.Treatment(product.value, normalizeText(dose), lengthDays, withdrawalDays, normalizeText(notes)) }
    }
}

/** TP-03. */
data class TaskTemplateInput(
    val title: String? = null,
    val dueInDays: Int? = 0,
    val personId: UUID? = null,
    val notes: String? = null,
) : TemplateContentInput {
    override fun toContent(): Validated<TemplateContent> = validate {
        val title = required(normalizeText(title), ValidationError.TITLE_MISSING)
        check(dueInDays.isEmptyOrIn(Template.DUE_IN_DAYS), ValidationError.DUE_IN_DAYS_OUT_OF_RANGE)
        thenBuild { TemplateContent.Task(title.value, dueInDays ?: 0, personId, normalizeText(notes)) }
    }
}

/** TP-04. */
data class InspectionTemplateInput(
    val strength: Int? = null,
    val broodFrames: Int? = null,
    val eggsSeen: Boolean? = null,
    val openBroodSeen: Boolean? = null,
    val cappedBroodSeen: Boolean? = null,
    val queenSeen: Boolean? = null,
    val queenCells: QueenCells? = null,
    val queenlessSuspected: Boolean? = null,
    val foodStores: Int? = null,
    val notes: String? = null,
    /** BT-03: half points, 2 to 8. */
    val gentleness: Int? = null,
    val calmness: Int? = null,
    val swarmTendency: Int? = null,
) : TemplateContentInput {
    override fun toContent(): Validated<TemplateContent> = validate {
        val values = listOf(strength, broodFrames, eggsSeen, openBroodSeen, cappedBroodSeen, queenSeen, queenCells, queenlessSuspected, foodStores, gentleness, calmness, swarmTendency)
        check(values.any { it != null } || normalizeText(notes) != null, ValidationError.INSPECTION_TEMPLATE_EMPTY)
        check(strength.isEmptyOrIn(Scale1to5.RANGE), ValidationError.STRENGTH_OUT_OF_RANGE)
        check(foodStores.isEmptyOrIn(Scale1to5.RANGE), ValidationError.FOOD_STORES_OUT_OF_RANGE)
        check(broodFrames.isEmptyOrIn(InspectionInput.BROOD_FRAMES), ValidationError.BROOD_FRAMES_OUT_OF_RANGE)
        check(listOf(gentleness, calmness, swarmTendency).all { it.isEmptyOrIn(TraitScore.HALVES) }, ValidationError.TRAIT_OUT_OF_RANGE)
        thenBuild {
            TemplateContent.Inspection(
                strength = strength?.let(::Scale1to5),
                broodFrames = broodFrames,
                eggsSeen = eggsSeen,
                openBroodSeen = openBroodSeen,
                cappedBroodSeen = cappedBroodSeen,
                queenSeen = queenSeen,
                queenCells = queenCells,
                queenlessSuspected = queenlessSuspected,
                foodStores = foodStores?.let(::Scale1to5),
                notes = normalizeText(notes),
                gentleness = gentleness?.let(::TraitScore),
                calmness = calmness?.let(::TraitScore),
                swarmTendency = swarmTendency?.let(::TraitScore),
            )
        }
    }
}

/** FD-12: the unit is only read for [FeedKind.OTHER] (FD-02). */
data class FeedingTemplateInput(
    val feed: FeedKind? = null,
    val unit: FeedUnit? = null,
    val product: String? = null,
    val amountMilli: Int? = null,
    val notes: String? = null,
) : TemplateContentInput {
    override fun toContent(): Validated<TemplateContent> = validate {
        val feed = required(feed, ValidationError.FEED_MISSING)
        val product = normalizeText(product)
        check((product?.length ?: 0) <= Feeding.PRODUCT_MAX_LENGTH, ValidationError.FEEDING_PRODUCT_TOO_LONG)
        check(
            amountMilli == null || (amountMilli in Feeding.AMOUNT_MILLI_RANGE && amountMilli % Feeding.AMOUNT_MILLI_STEP == 0),
            ValidationError.FEEDING_AMOUNT_INVALID,
        )
        thenBuild { TemplateContent.Feeding(feed.value, unit.takeIf { feed.value == FeedKind.OTHER }, product, amountMilli, normalizeText(notes)) }
    }
}
