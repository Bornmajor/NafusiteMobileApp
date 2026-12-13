package com.majasociet.nafusitemobileapp.features.profile.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.majasociet.nafusitemobileapp.R
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.SegmentedStepper
import com.majasociet.nafusitemobileapp.shared.components.formScroll
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Scaffold for the profile screens: back and search buttons on top and an optional bottom action.
 *
 * @param modifier modifier for the scaffold
 * @param title optional screen title shown in the top bar between the back and search buttons
 * @param bottomAction optional content pinned to the bottom, such as a Save button
 * @param content screen content
 * @param navigateBack called when the back button is tapped
 * @param navigateToSearch called when the search button is tapped
 */
@Composable
fun ProfileScaffold(
    modifier: Modifier = Modifier,
    title: String? = null,
    bottomAction:(@Composable () -> Unit)?=null,
    content: @Composable () -> Unit,
    navigateBack:() -> Unit,
    navigateToSearch:() -> Unit
) {
    Scaffold(
        modifier = modifier.fillMaxSize().safeDrawingPadding(),
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = navigateBack
                ) {
                    Icon(
                        modifier= Modifier.size(30.dp),
                        painter = painterResource(R.drawable.arrow_back_24px),
                        contentDescription = "Go back"
                    )
                }
                if (title != null) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f).padding(horizontal = AppTheme.spacing.small).align(Alignment.CenterVertically)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                IconButton(
                    onClick = navigateToSearch
                ) {
                    Icon(
                        modifier= Modifier.size(30.dp),
                        painter = painterResource(R.drawable.baseline_search_24),
                        contentDescription = "Search"
                    )
                }

            }
        },
        bottomBar = {
            if(bottomAction != null){
                Box(
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(AppTheme.spacing.medium)
                ){
                    bottomAction()
                }
            }
        }
    ){ innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize()
                .padding(innerPadding)
                .padding(AppTheme.spacing.medium)
                // safeDrawingPadding() above already covers the keyboard, so only scroll here
                .formScroll(withImePadding = false)
        ) {
            content()
        }
    }
}