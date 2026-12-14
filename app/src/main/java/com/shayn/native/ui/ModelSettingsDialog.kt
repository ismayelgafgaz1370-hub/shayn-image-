package com.shayn.app.ui
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
@Composable
fun ModelSettingsDialog(initial:Triple<String,String,String>,onDismiss:()->Unit,onSave:(String,String,String)->Unit){
    var endpoint by remember{mutableStateOf(initial.first)}
    var key by remember{mutableStateOf(initial.second)}
    var model by remember{mutableStateOf(initial.third)}
    AlertDialog(onDismissRequest=onDismiss,title={Text("اتصال مدل هوش مصنوعی")},text={Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text("کلید API فقط روی همین دستگاه ذخیره می‌شود.")
        OutlinedTextField(endpoint,{endpoint=it},label={Text("Endpoint")},singleLine=true)
        OutlinedTextField(key,{key=it},label={Text("API Key")},singleLine=true)
        OutlinedTextField(model,{model=it},label={Text("Model")},singleLine=true)
    }},confirmButton={TextButton(onClick={onSave(endpoint,key,model)}){Text("ذخیره")}},dismissButton={TextButton(onClick=onDismiss){Text("لغو")}})
}