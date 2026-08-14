package com.moreplex.moreplexplus.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.moreplex.moreplexplus.data.remote.dto.vtu.BeneficiaryDto

@Composable
fun BeneficiarySelector(
    beneficiaries: List<BeneficiaryDto>,
    onOpen: () -> Unit,
    onSelect: (BeneficiaryDto) -> Unit,
    modifier: Modifier = Modifier,
) {
    var show by remember { mutableStateOf(false) }

    TextButton(onClick = { onOpen(); show = true }, modifier = modifier) {
        Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFFE50914), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("Select from beneficiary", color = Color(0xFFE50914), fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }

    if (show) {
        Dialog(onDismissRequest = { show = false }) {
            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF1A1A1A)) {
                Column(Modifier.padding(16.dp).fillMaxWidth()) {
                    Text("Beneficiaries", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(12.dp))
                    if (beneficiaries.isEmpty()) {
                        Text("No saved beneficiaries", color = Color.Gray, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
                    } else {
                        LazyColumn(Modifier.heightIn(max = 320.dp)) {
                            items(beneficiaries) { b ->
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { show = false; onSelect(b) }
                                        .padding(vertical = 10.dp)
                                ) {
                                    Text(b.name ?: b.identifier, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        listOfNotNull(b.provider, b.identifier).joinToString(" • "),
                                        color = Color.Gray, fontSize = 12.sp
                                    )
                                }
                                Divider(color = Color(0xFF2A2A2A))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { show = false }, modifier = Modifier.align(Alignment.End)) {
                        Text("Close", color = Color(0xFFE50914))
                    }
                }
            }
        }
    }
}
