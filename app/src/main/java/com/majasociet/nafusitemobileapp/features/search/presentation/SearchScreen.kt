package com.majasociet.nafusitemobileapp.features.search.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier


@Composable
fun SearchScreen(
    navigateBack:()-> Unit,
){
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Text("Search Screen")
    }
}