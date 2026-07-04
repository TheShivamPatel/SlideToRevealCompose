package com.swiftcommute.jclerning1.tipCalculator

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Preview
@Composable
fun TipCalculator() {

    var totalAmount = remember { mutableStateOf("") }
    var personCounter = remember { mutableStateOf(1) }
    var tipPercentage = remember { mutableStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
    ) {
        TopHeader(amount =  getTotalHeaderAmount(totalAmount.value, personCounter.value, tipPercentage.value))
        Spacer(Modifier.height(10.dp))
        UserInputArea(totalAmount.value, personCounter.value, tipPercentage.value,
            {
                if (it < 0) {
                    if (personCounter.value != 1) {
                        personCounter.value--
                    }
                } else {
                    personCounter.value++
                }
            }, { amount ->
                totalAmount.value = amount
            }, { percentage ->
                tipPercentage.value = percentage
            })
    }
}
