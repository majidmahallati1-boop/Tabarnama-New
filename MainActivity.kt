package ir.tabarnama.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import org.json.JSONArray
import org.json.JSONObject

private val Navy = Color(0xFF172B3A)
private val Gold = Color(0xFFB18A45)
private val Cream = Color(0xFFF5F0E5)
private val Ink = Color(0xFF263238)

data class Person(val id: String, val name: String, val birth: String="", val death: String="",
                  val gender: String="نامشخص", val fatherId: String="", val motherId: String="",
                  val spouseId: String="", val notes: String="")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TabarnamaApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabarnamaApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("tabarnama", android.content.Context.MODE_PRIVATE) }
    val people = remember {
        mutableStateListOf<Person>().apply {
            val raw = prefs.getString("people", null)
            if (raw != null) {
                try {
                    val arr = JSONArray(raw)
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(Person(o.optString("id"), o.optString("name"), o.optString("birth"), o.optString("death"),
                            o.optString("gender"), o.optString("fatherId"), o.optString("motherId"),
                            o.optString("spouseId"), o.optString("notes")))
                    }
                } catch (_: Exception) { clear() }
            }
        }
    }
    fun save() {
        val arr = JSONArray()
        people.forEach { p -> arr.put(JSONObject().apply {
            put("id",p.id); put("name",p.name); put("birth",p.birth); put("death",p.death)
            put("gender",p.gender); put("fatherId",p.fatherId); put("motherId",p.motherId)
            put("spouseId",p.spouseId); put("notes",p.notes)
        }) }
        prefs.edit().putString("people", arr.toString()).apply()
    }
    var page by remember { mutableStateOf("home") }
    var selectedId by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf("") }
    MaterialTheme(colorScheme = lightColorScheme(primary=Navy, secondary=Gold, background=Cream, surface=Color.White)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(containerColor= Cream,
                topBar = { TopAppBar(title={ Text(when(page){"tree"->"درخت خانوادگی";"profile"->"پرونده شخص";"form"->if(editingId.isBlank()) "افزودن عضو" else "ویرایش عضو";else->"تبارنامه"}, color=Color.White, fontWeight=FontWeight.Bold) },
                    colors=TopAppBarDefaults.topAppBarColors(containerColor=Navy),
                    navigationIcon={ if(page!="home") Text("بازگشت", Modifier.clickable { page="home" }.padding(horizontal=12.dp), color=Gold) }) },
                bottomBar = { NavigationBar(containerColor=Navy) {
                    NavigationBarItem(page=="home",{page="home"},{Icon(Icons.Default.Home,null)},label={Text("خانه")},colors=navColors())
                    NavigationBarItem(page=="tree",{page="tree"},{Icon(Icons.Default.AccountTree,null)},label={Text("درخت")},colors=navColors())
                    NavigationBarItem(page=="form",{editingId="";page="form"},{Icon(Icons.Default.Add,null)},label={Text("افزودن")},colors=navColors())
                } }
            ) { padding ->
                Box(Modifier.padding(padding).fillMaxSize()) {
                    when(page) {
                        "tree" -> TreePage(people, onSelect={selectedId=it;page="profile"})
                        "profile" -> people.find { it.id==selectedId }?.let { p ->
                            ProfilePage(p, people, onEdit={editingId=p.id;page="form"}, onSelect={selectedId=it})
                        } ?: HomePage(people.size,{page="tree"},{editingId="";page="form"})
                        "form" -> PersonForm(people, editingId, onSave={ p ->
                            val idx=people.indexOfFirst { it.id==p.id }
                            if(idx>=0) people[idx]=p else people.add(p)
                            save(); selectedId=p.id; page="profile"
                        })
                        else -> HomePage(people.size,{page="tree"},{editingId="";page="form"})
                    }
                }
            }
        }
    }
}

@Composable private fun navColors() = NavigationBarItemDefaults.colors(selectedIconColor=Gold, selectedTextColor=Color.White, unselectedIconColor=Color.LightGray, unselectedTextColor=Color.LightGray, indicatorColor=Color(0xFF30495A))

@Composable
fun HomePage(count:Int, onTree:()->Unit, onAdd:()->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Column(Modifier.fillMaxWidth().background(Navy,RoundedCornerShape(24.dp)).padding(24.dp), horizontalAlignment=Alignment.CenterHorizontally) {
            Text("❖", color=Gold, fontSize=40.sp)
            Text("تبارنامه", color=Color.White, fontSize=30.sp, fontWeight=FontWeight.Bold)
            Text("یادگار نسل‌ها", color=Gold, fontSize=16.sp)
            Text("روایت خانواده، از نسلی به نسل دیگر", color=Color.White, fontSize=13.sp)
        }
        Text("خانواده من", color=Navy, fontSize=21.sp, fontWeight=FontWeight.Bold)
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            StatCard("اعضای ثبت‌شده",count.toString(),Modifier.weight(1f))
            StatCard("نسل‌ها","قابل توسعه",Modifier.weight(1f))
        }
        ActionCard("مشاهده شجره‌نامه","روی هر شخص بزنید تا پرونده‌اش باز شود","🌳",onTree)
        ActionCard("افزودن عضو خانواده","ثبت مشخصات و پیوندهای خانوادگی","＋",onAdd)
        Text("اطلاعات فقط روی همین دستگاه ذخیره می‌شود.", color=Color.Gray, fontSize=12.sp, modifier=Modifier.fillMaxWidth(), textAlign=TextAlign.Center)
    }
}
@Composable fun StatCard(label:String,value:String,modifier:Modifier=Modifier) {
    Card(modifier, colors=CardDefaults.cardColors(containerColor=Color.White)) {
        Column(Modifier.fillMaxWidth().padding(15.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Text(value,color=Gold,fontWeight=FontWeight.Bold,fontSize=20.sp); Text(label,color=Ink,fontSize=12.sp)
        }
    }
}
@Composable fun ActionCard(title:String,sub:String,icon:String,onClick:()->Unit) {
    Card(Modifier.fillMaxWidth().clickable { onClick() },colors=CardDefaults.cardColors(containerColor=Color.White),shape=RoundedCornerShape(18.dp)) {
        Row(Modifier.padding(17.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(icon,color=Gold,fontSize=28.sp); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)){Text(title,color=Navy,fontWeight=FontWeight.Bold);Text(sub,color=Color.Gray,fontSize=12.sp)}
            Text("‹",color=Gold,fontSize=26.sp)
        }
    }
}
@Composable
fun TreePage(people:List<Person>, onSelect:(String)->Unit) {
    val roots=people.filter { it.fatherId.isBlank() && it.motherId.isBlank() }
    LazyColumn(Modifier.fillMaxSize().padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        item { Text("برای دیدن اطلاعات، روی کارت هر شخص بزنید",color=Color.Gray,fontSize=13.sp); Spacer(Modifier.height(12.dp)) }
        if(people.isEmpty()) item { Text("هنوز عضوی ثبت نشده است. از بخش افزودن شروع کنید.",color=Ink,textAlign=TextAlign.Center,modifier=Modifier.padding(24.dp)) }
        items(roots) { root ->
            TreePersonCard(root, onSelect)
            val spouse=people.find { it.id==root.spouseId }
            if(spouse!=null) TreePersonCard(spouse,onSelect)
            val children=people.filter { it.fatherId==root.id || it.motherId==root.id }
            if(children.isNotEmpty()) {
                Text("│",color=Gold,fontSize=22.sp)
                children.forEach { TreePersonCard(it,onSelect) }
            }
            Spacer(Modifier.height(12.dp))
        }
        item { Text("برای افزودن نسل‌های بیشتر، از فرم افزودن عضو استفاده کنید.",color=Color.Gray,fontSize=12.sp) }
    }
}
@Composable fun TreePersonCard(p:Person,onClick:(String)->Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical=4.dp).clickable { onClick(p.id) },
        colors=CardDefaults.cardColors(containerColor=Color.White), border=BorderStroke(1.dp,Gold.copy(alpha=.6f))) {
        Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(Cream,CircleShape),contentAlignment=Alignment.Center){Icon(Icons.Default.Person,null,tint=Gold)}
            Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)){Text(p.name,color=Navy,fontWeight=FontWeight.Bold);Text(p.birth.ifBlank{"تاریخ تولد ثبت نشده"},color=Color.Gray,fontSize=11.sp)}
            Text("مشاهده ‹",color=Gold,fontSize=12.sp)
        }
    }
}
@Composable
fun ProfilePage(p:Person, people:List<Person>, onEdit:()->Unit, onSelect:(String)->Unit) {
    val spouse=people.find { it.id==p.spouseId } ?: people.find { it.spouseId==p.id }
    val children=people.filter { it.fatherId==p.id || it.motherId==p.id }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Box(Modifier.size(84.dp).background(Navy,CircleShape),contentAlignment=Alignment.Center){Icon(Icons.Default.Person,null,tint=Gold,modifier=Modifier.size(42.dp))}
        Spacer(Modifier.height(10.dp)); Text(p.name,color=Navy,fontSize=23.sp,fontWeight=FontWeight.Bold)
        Text("پرونده خانوادگی",color=Gold)
        Spacer(Modifier.height(14.dp))
        InfoLine("جنسیت",p.gender); InfoLine("تولد",p.birth.ifBlank{"ثبت نشده"}); InfoLine("درگذشت",p.death.ifBlank{"ثبت نشده"})
        InfoLine("یادداشت",p.notes.ifBlank{"بدون یادداشت"})
        Button(onClick=onEdit,colors=ButtonDefaults.buttonColors(containerColor=Navy),modifier=Modifier.fillMaxWidth()) { Text("ویرایش مشخصات") }
        Text("همسر",color=Gold,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=14.dp))
        if(spouse!=null) TreePersonCard(spouse,onSelect) else Text("ثبت نشده",color=Color.Gray)
        Text("فرزندان",color=Gold,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=12.dp))
        if(children.isEmpty()) Text("فرزندی ثبت نشده",color=Color.Gray)
        children.forEach { TreePersonCard(it,onSelect) }
    }
}
@Composable fun InfoLine(label:String,value:String) {
    Card(Modifier.fillMaxWidth().padding(vertical=3.dp),colors=CardDefaults.cardColors(containerColor=Color.White)) {
        Row(Modifier.padding(12.dp)){Text("$label: ",color=Gold,fontWeight=FontWeight.Bold);Text(value,color=Ink)}
    }
}
@Composable
fun PersonForm(people:List<Person>, editingId:String, onSave:(Person)->Unit) {
    val old=people.find { it.id==editingId }
    var name by remember(editingId) { mutableStateOf(old?.name ?: "") }
    var birth by remember(editingId) { mutableStateOf(old?.birth ?: "") }
    var death by remember(editingId) { mutableStateOf(old?.death ?: "") }
    var gender by remember(editingId) { mutableStateOf(old?.gender ?: "نامشخص") }
    var father by remember(editingId) { mutableStateOf(old?.fatherId ?: "") }
    var mother by remember(editingId) { mutableStateOf(old?.motherId ?: "") }
    var spouse by remember(editingId) { mutableStateOf(old?.spouseId ?: "") }
    var notes by remember(editingId) { mutableStateOf(old?.notes ?: "") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        Text(if(old==null)"ثبت عضو جدید" else "ویرایش عضو",color=Navy,fontSize=21.sp,fontWeight=FontWeight.Bold)
        OutlinedTextField(name,{name=it},label={Text("نام و نام خانوادگی *")},modifier=Modifier.fillMaxWidth(),singleLine=true)
        OutlinedTextField(birth,{birth=it},label={Text("تاریخ تولد")},modifier=Modifier.fillMaxWidth())
        OutlinedTextField(death,{death=it},label={Text("تاریخ وفات")},modifier=Modifier.fillMaxWidth())
        Text("جنسیت",color=Gold)
        Row { listOf("مرد","زن","نامشخص").forEach { g -> Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically){RadioButton(gender==g,{gender=g});Text(g,fontSize=12.sp)} } }
        PersonPicker("پدر",people,father){father=it}
        PersonPicker("مادر",people,mother){mother=it}
        PersonPicker("همسر",people,spouse){spouse=it}
        OutlinedTextField(notes,{notes=it},label={Text("زندگی‌نامه و یادداشت‌ها")},modifier=Modifier.fillMaxWidth(),minLines=3)
        Button(onClick={ if(name.isNotBlank()) onSave(Person(old?.id ?: java.util.UUID.randomUUID().toString(),name.trim(),birth,death,gender,father,mother,spouse,notes)) },
            enabled=name.isNotBlank(),modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Navy)) { Text("ذخیره اطلاعات") }
    }
}
@Composable fun PersonPicker(label:String,people:List<Person>,selected:String,onPick:(String)->Unit) {
    var expanded by remember { mutableStateOf(false) }
    val current=people.find { it.id==selected }?.name ?: "انتخاب نشده"
    Column {
        Text(label,color=Gold,fontWeight=FontWeight.Bold)
        Box {
            OutlinedButton(onClick={expanded=true},modifier=Modifier.fillMaxWidth()) { Text(current) }
            DropdownMenu(expanded,{expanded=false}) {
                DropdownMenuItem(text={Text("انتخاب نشده")},onClick={onPick("");expanded=false})
                people.forEach { p -> DropdownMenuItem(text={Text(p.name)},onClick={onPick(p.id);expanded=false}) }
            }
        }
    }
}
