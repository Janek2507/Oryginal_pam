package com.example.myapplication

import androidx.compose.ui.tooling.preview.Preview
import com.example.myapplication.ui.theme.MyApplicationTheme

@Composable
fun AppLayout() {
    Text(text = "To jest mój interfejs!")
}

// DODAJ TO TUTAJ:
@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AppLayoutPreview() {
    MyApplicationTheme {
        AppLayout()
    }
}