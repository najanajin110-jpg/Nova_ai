import React, { useState } from "react";
import { SafeAreaView, ScrollView, View, Text, TouchableOpacity, TextInput, StyleSheet, StatusBar } from "react-native";

const palette = {
  bg: "#F4F7FA", card: "#FFFFFF", ink: "#172B4D", muted: "#66758A",
  blue: "#176B87", teal: "#168A78", amber: "#B7791F", red: "#B54747",
  line: "#E3EAF0", pale: "#EAF3F6"
};

const initialIncidents = [
  { id: 1, title: "نیاز به کمک پزشکی", place: "محدوده شمالی میدان", status: "در حال پیگیری", tone: "amber", time: "۱۰:۲۴" },
  { id: 2, title: "انسداد مسیر عبور آمبولانس", place: "خیابان شرقی", status: "رفع‌شده", tone: "teal", time: "۱۰:۰۸" },
  { id: 3, title: "تراکم بالای جمعیت", place: "ورودی غربی", status: "نیازمند بررسی", tone: "red", time: "۰۹:۵۲" }
];

function Chip({ children, tone = "blue" }) {
  const color = tone === "red" ? palette.red : tone === "amber" ? palette.amber : tone === "teal" ? palette.teal : palette.blue;
  return <View style={[styles.chip, { backgroundColor: color + "14" }]}><Text style={{ color, fontSize: 11, fontWeight: "700" }}>{children}</Text></View>;
}

function Action({ title, subtitle, icon, onPress, tone = "blue" }) {
  return (
    <TouchableOpacity onPress={onPress} activeOpacity={0.8} style={styles.action}>
      <View style={[styles.actionIcon, { backgroundColor: (tone === "teal" ? palette.teal : tone === "amber" ? palette.amber : palette.blue) + "16" }]}>
        <Text style={{ fontSize: 21 }}>{icon}</Text>
      </View>
      <View style={{ flex: 1 }}>
        <Text style={styles.actionTitle}>{title}</Text>
        <Text style={styles.actionSub}>{subtitle}</Text>
      </View>
      <Text style={styles.arrow}>‹</Text>
    </TouchableOpacity>
  );
}

export default function App() {
  const [tab, setTab] = useState("home");
  const [incidents, setIncidents] = useState(initialIncidents);
  const [report, setReport] = useState("");
  const [place, setPlace] = useState("");
  const [notice, setNotice] = useState("وضعیت سامانه عادی است؛ اطلاعات این نسخه نمایشی است.");

  const addReport = () => {
    if (!report.trim()) { setNotice("لطفاً شرح کوتاه حادثه را وارد کنید."); return; }
    setIncidents([{ id: Date.now(), title: report.trim(), place: place.trim() || "مکان ثبت‌نشده", status: "ثبت‌شده", tone: "blue", time: "اکنون" }, ...incidents]);
    setReport(""); setPlace(""); setNotice("گزارش در نمونه محلی ثبت شد."); setTab("incidents");
  };

  const Header = () => (
    <View style={styles.header}>
      <View>
        <Text style={styles.eyebrow}>مرکز هماهنگی ایمنی عمومی</Text>
        <Text style={styles.heading}>ایمنی تجمعات</Text>
      </View>
      <View style={styles.headerMark}><Text style={{ color: "#fff", fontSize: 20 }}>✚</Text></View>
    </View>
  );

  const BottomNav = () => (
    <View style={styles.nav}>
      {[["home","خانه","⌂"],["incidents","گزارش‌ها","▤"],["report","ثبت حادثه","＋"],["safety","ایمنی","♡"]].map(([key,label,icon]) => (
        <TouchableOpacity key={key} style={styles.navItem} onPress={() => setTab(key)}>
          <Text style={{ fontSize: 19, color: tab === key ? palette.blue : palette.muted }}>{icon}</Text>
          <Text style={[styles.navLabel, tab === key && { color: palette.blue, fontWeight: "800" }]}>{label}</Text>
        </TouchableOpacity>
      ))}
    </View>
  );

  return (
    <SafeAreaView style={styles.safe}>
      <StatusBar barStyle="dark-content" backgroundColor={palette.bg} />
      <Header />
      <ScrollView contentContainerStyle={styles.content}>
        {tab === "home" && <>
          <View style={styles.welcome}>
            <Text style={styles.welcomeTitle}>داشبورد عملیات ایمنی</Text>
            <Text style={styles.welcomeSub}>نمای کلی رخدادها و درخواست‌های کمک</Text>
            <View style={styles.statusLine}><View style={styles.dot} /><Text style={styles.statusText}>{notice}</Text></View>
          </View>
          <View style={styles.metrics}>
            <View style={styles.metric}><Text style={styles.metricNum}>{incidents.length}</Text><Text style={styles.metricLabel}>گزارش‌ها</Text></View>
            <View style={styles.metric}><Text style={[styles.metricNum,{color:palette.amber}]}>۱</Text><Text style={styles.metricLabel}>در انتظار رسیدگی</Text></View>
            <View style={styles.metric}><Text style={[styles.metricNum,{color:palette.teal}]}>۲</Text><Text style={styles.metricLabel}>خدمات امدادی</Text></View>
          </View>
          <Text style={styles.sectionTitle}>دسترسی سریع</Text>
          <Action icon="＋" title="ثبت گزارش حادثه" subtitle="ثبت نیاز پزشکی، انسداد یا خطر محیطی" onPress={() => setTab("report")} />
          <Action icon="⌖" title="نمای کلی منطقه" subtitle="نمایش وضعیت‌های تجمیعی؛ بدون ردیابی افراد" onPress={() => setTab("safety")} tone="teal" />
          <Action icon="♡" title="راهنمای ایمنی و خروج" subtitle="اطلاعات کمک‌رسانی و مسیرهای امن" onPress={() => setTab("safety")} tone="amber" />
          <Text style={styles.sectionTitle}>آخرین گزارش‌ها</Text>
          {incidents.slice(0,2).map(item => <Incident key={item.id} item={item} />)}
        </>}
        {tab === "incidents" && <>
          <Text style={styles.pageTitle}>گزارش‌های ثبت‌شده</Text>
          <Text style={styles.pageSub}>گزارش‌ها برای هماهنگی خدمات امدادی و رفع خطرهای محیطی هستند.</Text>
          {incidents.map(item => <Incident key={item.id} item={item} />)}
        </>}
        {tab === "report" && <>
          <Text style={styles.pageTitle}>ثبت گزارش جدید</Text>
          <Text style={styles.pageSub}>فقط اطلاعات لازم برای رسیدگی به خطر یا درخواست کمک را ثبت کنید.</Text>
          <View style={styles.formCard}>
            <Text style={styles.fieldLabel}>شرح کوتاه حادثه یا نیاز</Text>
            <TextInput value={report} onChangeText={setReport} placeholder="مثلاً درخواست کمک پزشکی یا انسداد مسیر امداد" placeholderTextColor="#91A0B2" style={[styles.input,styles.multiline]} multiline textAlign="right" />
            <Text style={styles.fieldLabel}>مکان تقریبی (اختیاری)</Text>
            <TextInput value={place} onChangeText={setPlace} placeholder="مثلاً ورودی شمالی میدان" placeholderTextColor="#91A0B2" style={styles.input} textAlign="right" />
            <TouchableOpacity style={styles.primaryButton} onPress={addReport}><Text style={styles.primaryButtonText}>ثبت گزارش</Text></TouchableOpacity>
            <Text style={styles.helper}>از واردکردن نام، تصویر چهره یا مشخصات هویتی افراد خودداری کنید.</Text>
          </View>
        </>}
        {tab === "safety" && <>
          <Text style={styles.pageTitle}>راهنمای ایمنی عمومی</Text>
          <Text style={styles.pageSub}>اطلاعات نمونه؛ مسیرها و شماره‌های محلی باید توسط مسئول مجاز تأیید شوند.</Text>
          <View style={styles.infoCard}><Chip tone="teal">توصیه ایمنی</Chip><Text style={styles.infoTitle}>مسیرهای خروج را باز نگه دارید</Text><Text style={styles.infoText}>از ایجاد مانع در مسیرهای امدادی و خروج اضطراری جلوگیری کنید. در ازدحام، از هل‌دادن و حرکت خلاف جریان جمعیت پرهیز کنید.</Text></View>
          <View style={styles.infoCard}><Chip tone="amber">درخواست کمک</Chip><Text style={styles.infoTitle}>نیاز پزشکی یا خطر فوری</Text><Text style={styles.infoText}>با خدمات اضطراری محلی تماس بگیرید و محل حادثه را تا حد امکان دقیق و بدون انتشار اطلاعات هویتی گزارش کنید.</Text></View>
          <View style={styles.infoCard}><Chip>نمای منطقه</Chip><Text style={styles.infoTitle}>وضعیت تراکم: داده موجود نیست</Text><Text style={styles.infoText}>این نسخه به دوربین، GPS افراد یا سامانه نقشه زنده متصل نیست. هیچ موقعیت فردی جمع‌آوری نمی‌شود.</Text></View>
          <TouchableOpacity style={styles.secondaryButton} onPress={() => setNotice("درخواست هماهنگی امدادی در نسخه نمایشی ثبت نشده است؛ با خدمات اضطراری محلی تماس بگیرید.")}><Text style={styles.secondaryButtonText}>نمایش راهنمای تماس اضطراری</Text></TouchableOpacity>
        </>}
      </ScrollView>
      <BottomNav />
    </SafeAreaView>
  );
}

function Incident({ item }) {
  return <View style={styles.incident}>
    <View style={{ flex: 1 }}>
      <Text style={styles.incidentTitle}>{item.title}</Text>
      <Text style={styles.incidentPlace}>{item.place} · {item.time}</Text>
    </View>
    <Chip tone={item.tone}>{item.status}</Chip>
  </View>;
}

const styles = StyleSheet.create({
  safe:{flex:1,backgroundColor:palette.bg},
  header:{paddingHorizontal:20,paddingTop:14,paddingBottom:16,flexDirection:"row",justifyContent:"space-between",alignItems:"center"},
  eyebrow:{fontSize:11,color:palette.muted,marginBottom:4,textAlign:"right"},
  heading:{fontSize:23,fontWeight:"900",color:palette.ink,textAlign:"right"},
  headerMark:{width:42,height:42,borderRadius:14,backgroundColor:palette.blue,alignItems:"center",justifyContent:"center"},
  content:{paddingHorizontal:18,paddingBottom:26},
  welcome:{backgroundColor:palette.ink,borderRadius:20,padding:18,marginBottom:14},
  welcomeTitle:{fontSize:18,fontWeight:"800",color:"#fff",textAlign:"right"},
  welcomeSub:{fontSize:12,color:"#C7D5E4",textAlign:"right",marginTop:5},
  statusLine:{marginTop:16,paddingTop:12,borderTopWidth:1,borderTopColor:"#ffffff22",flexDirection:"row-reverse",alignItems:"center",gap:7},
  dot:{width:8,height:8,borderRadius:4,backgroundColor:"#5BD0A8"},
  statusText:{fontSize:11,color:"#E3EDF5",flex:1,textAlign:"right"},
  metrics:{flexDirection:"row-reverse",gap:9,marginBottom:20},
  metric:{flex:1,backgroundColor:palette.card,borderRadius:15,padding:13,alignItems:"center",borderWidth:1,borderColor:palette.line},
  metricNum:{fontSize:22,fontWeight:"900",color:palette.blue},
  metricLabel:{fontSize:10,color:palette.muted,marginTop:4,textAlign:"center"},
  sectionTitle:{fontSize:15,fontWeight:"800",color:palette.ink,textAlign:"right",marginTop:8,marginBottom:10},
  action:{backgroundColor:palette.card,borderRadius:15,padding:13,marginBottom:9,flexDirection:"row-reverse",alignItems:"center",gap:12,borderWidth:1,borderColor:palette.line},
  actionIcon:{width:42,height:42,borderRadius:13,alignItems:"center",justifyContent:"center"},
  actionTitle:{fontSize:13,fontWeight:"800",color:palette.ink,textAlign:"right"},
  actionSub:{fontSize:10,color:palette.muted,textAlign:"right",marginTop:4},
  arrow:{fontSize:24,color:palette.muted},
  nav:{height:67,backgroundColor:"#fff",borderTopWidth:1,borderTopColor:palette.line,flexDirection:"row-reverse",justifyContent:"space-around",alignItems:"center"},
  navItem:{alignItems:"center",gap:3,minWidth:62},
  navLabel:{fontSize:10,color:palette.muted},
  pageTitle:{fontSize:20,fontWeight:"900",color:palette.ink,textAlign:"right",marginTop:8},
  pageSub:{fontSize:12,color:palette.muted,textAlign:"right",lineHeight:20,marginTop:6,marginBottom:16},
  incident:{backgroundColor:"#fff",borderRadius:15,padding:14,marginBottom:9,flexDirection:"row-reverse",alignItems:"center",gap:8,borderWidth:1,borderColor:palette.line},
  incidentTitle:{fontSize:13,fontWeight:"800",color:palette.ink,textAlign:"right"},
  incidentPlace:{fontSize:10,color:palette.muted,textAlign:"right",marginTop:5},
  chip:{paddingHorizontal:9,paddingVertical:6,borderRadius:20,alignSelf:"center"},
  formCard:{backgroundColor:"#fff",borderRadius:18,padding:16,borderWidth:1,borderColor:palette.line},
  fieldLabel:{fontSize:12,fontWeight:"800",color:palette.ink,textAlign:"right",marginBottom:8,marginTop:5},
  input:{borderWidth:1,borderColor:palette.line,borderRadius:12,padding:12,fontSize:12,color:palette.ink,marginBottom:14,backgroundColor:"#FBFCFD"},
  multiline:{minHeight:92,textAlignVertical:"top"},
  primaryButton:{backgroundColor:palette.blue,borderRadius:12,padding:14,alignItems:"center",marginTop:4},
  primaryButtonText:{color:"#fff",fontWeight:"800",fontSize:13},
  helper:{fontSize:10,color:palette.muted,textAlign:"right",lineHeight:17,marginTop:12},
  infoCard:{backgroundColor:"#fff",borderRadius:16,padding:16,marginBottom:11,borderWidth:1,borderColor:palette.line},
  infoTitle:{fontSize:14,fontWeight:"800",color:palette.ink,textAlign:"right",marginTop:12},
  infoText:{fontSize:12,color:palette.muted,textAlign:"right",lineHeight:22,marginTop:7},
  secondaryButton:{borderWidth:1,borderColor:palette.blue,borderRadius:12,padding:13,alignItems:"center",marginTop:4},
  secondaryButtonText:{color:palette.blue,fontWeight:"800",fontSize:12}
});
