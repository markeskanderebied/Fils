package com.markeskanderebied.fils.ui.expenses

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.markeskanderebied.fils.core.labelRes
import com.markeskanderebied.fils.domain.model.Category

/** The category's name in the phone's language, for the screen. */
@Composable
fun Category.labelText(): String = stringResource(labelRes())
