package com.shayn.app.ui
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
@Composable
fun CodeSettingsDialog(initial:Triple<String,String,String>,onDismiss:()->Unit,onSave:(String,String,String)->Unit){
    var token by remember{mutableStateOf(initial.first)}
    var repo by remember{mutableStateOf(initial.second)}
    var branch by remember{mutableStateOf(initial.third)}
    AlertDialog(onDismissRequest=onDismiss,title={Text("دسترسی کدهای شاین")},text={Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text("با این اتصال، شاین می‌تواند کد مخزن را بخواند و با دستور چت تغییر دهد و commit بسازد.")
        Text("برای GitHub از Fine-grained token با دسترسی Contents: Read and write استفاده کن.")
        OutlinedTextField(token,{token=it},label={Text("GitHub Token")},singleLine=true)
        OutlinedTextField(repo,{repo=it},label={Text("Repository")},singleLine=true)
        OutlinedTextField(branch,{branch=it},label={Text("Branch")},singleLine=true)
    }},confirmButton={TextButton(onClick={onSave(token,repo,branch)}){Text("ذخیره")}},dismissButton={TextButton(onClick=onDismiss){Text("لغو")}})
}