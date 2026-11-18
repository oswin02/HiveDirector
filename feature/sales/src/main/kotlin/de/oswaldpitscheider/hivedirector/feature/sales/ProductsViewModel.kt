package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.ProductRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.UUID
import javax.inject.Inject

data class ProductRow(
    val id: UUID,
    val name: String,
    val honeyType: String?,
    val jarGrams: Int?,
    val consumerPriceCents: Int,
    val retailerPriceCents: Int?,
    val active: Boolean,
)

data class ProductsState(val loading: Boolean = true, val items: List<ProductRow> = emptyList())

/** SA-01: the products honey is sold as, by name; a tap opens a product on its own screen (LF-14, LF-23). */
@HiltViewModel
class ProductsViewModel @Inject constructor(products: ProductRepository) : ViewModel() {

    val state: StateFlow<ProductsState> = products.observeAll().map { list ->
        ProductsState(
            loading = false,
            items = list.map { ProductRow(it.meta.id, it.name, it.honeyType, it.jarGrams, it.consumerPriceCents, it.retailerPriceCents, it.active) },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ProductsState())
}
