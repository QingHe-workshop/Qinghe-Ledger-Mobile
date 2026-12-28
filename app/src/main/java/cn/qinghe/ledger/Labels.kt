package cn.qinghe.ledger

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import cn.qinghe.ledger.R.drawable as I
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable internal fun Manager(m: BookModel, initial: String) {
    var type by remember { mutableStateOf(initial) }
    val tag = type=="tag"
    val title = if(tag) "标签" else "分类"
    val labels = if(tag) m.meta.tags.values.toList() else m.meta.categories.values.filter { it.kind == type }
    var editing by remember { mutableStateOf<Label?>(null) }
    var show by remember { mutableStateOf(false) }
    BackHandler { m.manager=null }
    Column(Modifier.fillMaxSize().padding(horizontal=14.dp)) {
        Line(Modifier.padding(vertical=8.dp)) {
            Action(I.ic_arrowleft,"返回") { m.manager=null }
            Title(title+"管理",size=20)
            Action(I.ic_plus,"新建$title",accent) { editing=null;show=true }
        }
        if(!tag) Box(Modifier.fillMaxWidth().background(paper,soft).padding(6.dp),Alignment.Center) {
            Kinds(type,true) { type=it }
        }
        LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            items(labels,key={it.id}) { t ->
                Line(Modifier.clip(soft).background(paper).clickable { editing=t;show=true }.padding(12.dp)) {
                    Badge(t.emoji,size=38)
                    Title(t.title,Modifier.weight(1f).padding(horizontal=10.dp),16)
                    if(t.old) Hint("仅旧账")
                    Glyph(I.ic_pencil,"编辑$title",18,muted)
                }
            }
            if(labels.isEmpty()) item { Hint("还没有标签，可以用它标记旅行、家庭等开销。") }
            item { Primary("＋ 新建$title") { editing=null;show=true } }
        }
    }
    if(show) LabelForm(m,type,editing,{show=false}) { show=false }
}

@Composable internal fun LabelForm(m: BookModel, type: String, label: Label?, close: () -> Unit, done: (String) -> Unit) {
    val tag=type=="tag"
    val noun=if(tag) "标签" else kindName(type)+"分类"
    var name by remember { mutableStateOf(label?.name.orEmpty()) }
    var emoji by remember { mutableStateOf(label?.emoji ?: if(tag) "" else "📁") }
    var deleting by remember { mutableStateOf(false) }
    val options=m.meta.choices(type).filter { it.id!=label?.id }
    var to by remember { mutableStateOf(options.firstOrNull()?.id.orEmpty()) }
    if (deleting && label!=null) {
        Modal("删除$noun",{deleting=false},{
            Primary("确认删除",tag || to.isNotBlank(),true) { m.label(tag,type,label.id,name,emoji,to) { close() } }
        }) {
            Text(when {
                tag -> "将移除所有账单中的这个标签，保留账单和其他标签。"
                options.isEmpty() -> "请至少保留一个$noun。"
                else -> "选择一个分类接收「${label.name}」下的全部账单。"
            })
            Chips { options.forEach { t -> Chip(t.display,t.id==to) { to=t.id } } }
        }
        return
    }
    Modal((if(label==null) "新建" else "编辑")+noun,close,{
        Line {
            if(label!=null) Link("删除",danger) { deleting=true }
            Box(Modifier.weight(1f)) { Primary("保存",name.isNotBlank()) {
                m.label(tag,type,label?.id.orEmpty(),name.trim(),emoji.trim(),null,done)
            } }
        }
    }) {
        Row(horizontalArrangement=Arrangement.spacedBy(9.dp)) {
            OutlinedTextField(emoji,{ if(it.length<=32) emoji=it },Modifier.width(76.dp),label={ Text("表情") },singleLine=true)
            OutlinedTextField(name,{ if(it.length<=60) name=it },Modifier.weight(1f),label={ Text(noun+"名称") },singleLine=true)
        }
        if(label?.old==true) Hint("此分类仅用于旧账。保存后，新建收入也可选择它。")
        EmojiPicker(emoji) { emoji=it }
    }
}
@Composable private fun EmojiPicker(selected: String, pick: (String) -> Unit) {
    val app=LocalContext.current.applicationContext
    val groups by produceState<Map<String,List<String>>>(emptyMap()) {
        value=withContext(Dispatchers.IO) {
            app.assets.open("emoji.txt").bufferedReader().useLines { lines ->
                lines.associate { it.substringBefore(' ') to it.substringAfter(' ').split(" ") }
            }
        }
    }
    var q by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("常用") }
    var expanded by remember { mutableStateOf(false) }
    OutlinedTextField(q,{q=it},Modifier.fillMaxWidth(),placeholder={Text("搜索表情，如咖啡、地铁")},singleLine=true)
    @Composable fun Group(s: String) { Chip(s,s==group && q.isBlank()) { group=s;expanded=false;q="" } }
    if(expanded) Chips { groups.keys.forEach { Group(it) } }
    else Line {
        LazyRow(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            items(groups.keys.toList()) { Group(it) }
        }
        Action(I.ic_chevrondown,"展开表情分组") { expanded=true }
    }
    val results=remember(groups,group,q) {
        (if (q.isBlank()) groups[group].orEmpty() else groups.flatMap { (title,items) ->
            items.filter { (title+it).contains(q.trim(),true) }
        }).map { it.substringBefore("/") }.distinct()
    }
    if(results.isEmpty()) Hint("没找到表情，换个关键词试试")
    Chips {
        results.forEach { s ->
            Box(Modifier.size(41.dp).clip(soft).background(if(s==selected) tint else base).clickable { pick(s) },Alignment.Center) {
                Text(s,fontSize=22.sp)
            }
        }
    }
    Hint("也可以点名称左侧的图标，用手机键盘输入表情。")
}
