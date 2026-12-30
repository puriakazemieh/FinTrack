package com.kazemieh.asset.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.asset.ui.list.formatAssetQuantity
import com.kazemieh.common.model.Asset
import com.kazemieh.common.model.AssetType
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackTitleMediumText
import com.kazemieh.designsystem.component.surface.FintrackCard
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun StocksPortfolio(
    assets: List<Asset>
) {
    val stocks = assets.filter { it.type == AssetType.STOCK }

    if (stocks.isEmpty()) return

    Column(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
    ) {
        FintrackTitleMediumText(stringResource(Res.string.title_stocks_portfolio))
        Spacer(modifier = Modifier.height(8.dp))

        stocks.forEach { stock ->
            FintrackCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                padding = 12.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FintrackBodyMediumText(stock.name)
                    FintrackBodyMediumText(
                        stringResource(
                            Res.string.label_shares_suffix,
                            stock.quantity.formatAssetQuantity()
                        )
                    )
                }
            }
        }
    }
}
