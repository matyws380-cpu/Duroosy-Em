package com.example.data

enum class CuratedChannelKind {
  CHANNEL_ID,
  CHANNEL_OR_PLAYLIST_URL,
  SEARCH_QUERY,
}

data class CuratedTeacherChannel(
  val title: String,
  val subtitle: String,
  val channelIdOrPlaylistUrl: String,
  val isPlaylistUrl: Boolean = false,
  val kind: CuratedChannelKind =
    when {
      channelIdOrPlaylistUrl.startsWith("http") && "/results?search_query=" in channelIdOrPlaylistUrl ->
        CuratedChannelKind.SEARCH_QUERY
      channelIdOrPlaylistUrl.startsWith("http") ->
        CuratedChannelKind.CHANNEL_OR_PLAYLIST_URL
      else -> CuratedChannelKind.CHANNEL_ID
    },
)

data class OfficialPlatformLink(
  val title: String,
  val subtitle: String,
  val url: String,
  val badge: String,
)

object EducationalCatalog {

  val officialPlatforms: List<OfficialPlatformLink> =
    listOf(
      OfficialPlatformLink(
        title = "منصة البكالوريا المصرية الرسمية (وزارة التربية والتعليم)",
        subtitle = "محتوى مرئي وملفات تأسيسية لجميع المسارات",
        url = "https://ellibrary.moe.gov.eg/EgyptianBaccalaureate/",
        badge = "رسمي مجاني",
      ),
      OfficialPlatformLink(
        title = "بنك المعرفة المصري (EKB)",
        subtitle = "مصادر علمية وتدريبات ومناهج تفاعلية معتمدة",
        url = "https://www.ekb.eg/",
        badge = "بنك المعرفة",
      ),
      OfficialPlatformLink(
        title = "منصة نجوى التعليمية (Nagwa)",
        subtitle = "شروحات وتدريبات رياضيات وفيزياء وكيمياء للمنهج المصري",
        url = "https://www.nagwa.com/ar/eg/",
        badge = "تمارين تفاعلية",
      ),
    )

  fun curatedChannelsForSubject(subjectName: String): List<CuratedTeacherChannel> {
    val norm = subjectName.trim().lowercase()
    return when {
      "عرب" in norm ->
        listOf(
          CuratedTeacherChannel(
            title = "بسطتهالك - أ. محمد صلاح (اللغة العربية)",
            subtitle = "شرح النحو والأدب والبلاغة بأسلوب شيق ومجاني",
            channelIdOrPlaylistUrl = "UCdur25RCItdfoXA89ORWSkw",
            kind = CuratedChannelKind.CHANNEL_ID,
          ),
          CuratedTeacherChannel(
            title = "أ. رضا الفاروق (شروحات ومراجعات عربي)",
            subtitle = "مراجعات ليالي الامتحان وحل تدريبات شاملة",
            channelIdOrPlaylistUrl = "UC7fHSfm6zxGJYC-P7RMzX7w",
            kind = CuratedChannelKind.CHANNEL_ID,
          ),
        )
      "إنجليز" in norm || "انجليز" in norm || "english" in norm ->
        listOf(
          CuratedTeacherChannel(
            title = "أ. عمرو رجب (English)",
            subtitle = "شرح القواعد والكلمات وحل الأسئلة خطوة بخطوة",
            channelIdOrPlaylistUrl = "https://www.youtube.com/@amroragab/videos",
            kind = CuratedChannelKind.CHANNEL_OR_PLAYLIST_URL,
          ),
          CuratedTeacherChannel(
            title = "بحث يوتيوب: جرامر وترجمة ومقال للبكالوريا",
            subtitle = "يفتح بحث يوتيوب مباشرة لأحدث شروحات اللغة الإنجليزية",
            channelIdOrPlaylistUrl = "https://www.youtube.com/results?search_query=شرح+انجليزي+ثانوية+بكالوريا+مصر",
            kind = CuratedChannelKind.SEARCH_QUERY,
          ),
        )
      "تاريخ" in norm ->
        listOf(
          CuratedTeacherChannel(
            title = "الخطة التعليمية - التاريخ المصري",
            subtitle = "دروس التاريخ والسرد المنظم للأحداث والفصول",
            channelIdOrPlaylistUrl = "https://www.youtube.com/@elkheta-seniors/videos",
            kind = CuratedChannelKind.CHANNEL_OR_PLAYLIST_URL,
          ),
          CuratedTeacherChannel(
            title = "بسطتهالك - الدراسات والتاريخ",
            subtitle = "مراجعات وتلخيصات خرائط ذهنية للتاريخ",
            channelIdOrPlaylistUrl = "UCdur25RCItdfoXA89ORWSkw",
            kind = CuratedChannelKind.CHANNEL_ID,
          ),
        )
      "فيزيا" in norm || "physics" in norm ->
        listOf(
          CuratedTeacherChannel(
            title = "الفيزياء مع م. محمود مجدي",
            subtitle = "شرح مبسط للمفاهيم والقوانين وحل مسائل الامتحانات",
            channelIdOrPlaylistUrl = "https://www.youtube.com/@PhysicsMahmoudMagdy/videos",
            kind = CuratedChannelKind.CHANNEL_OR_PLAYLIST_URL,
          ),
          CuratedTeacherChannel(
            title = "أ. محمد عبد المعبود (الفيزياء)",
            subtitle = "تأسيس وفهم عميق لأفكار الفيزياء ومسائل المستويات العليا",
            channelIdOrPlaylistUrl = "UCuFTsaKokXaSn3LlbvA9tdg",
            kind = CuratedChannelKind.CHANNEL_ID,
          ),
        )
      "رياض" in norm || "جبر" in norm || "تفاضل" in norm || "math" in norm ->
        listOf(
          CuratedTeacherChannel(
            title = "أ. لطفي زهران (الرياضيات)",
            subtitle = "شرح الجبر والتفاضل وحساب المثلثات بأبسط أسلوب",
            channelIdOrPlaylistUrl = "https://www.youtube.com/@-mrlotfyzahran4469/videos",
            kind = CuratedChannelKind.CHANNEL_OR_PLAYLIST_URL,
          ),
          CuratedTeacherChannel(
            title = "يلا نفهم Math - أحمد سرور",
            subtitle = "تمارين محلولة ومراجعات شاملة للرياضيات",
            channelIdOrPlaylistUrl = "https://www.youtube.com/@مستر-احمد-سرور/videos",
            kind = CuratedChannelKind.CHANNEL_OR_PLAYLIST_URL,
          ),
        )
      "كيميا" in norm || "chem" in norm ->
        listOf(
          CuratedTeacherChannel(
            title = "أ. خالد صقر (الكيمياء)",
            subtitle = "شرح المعادلات والكيمياء العامة والعضوية بوضوح",
            channelIdOrPlaylistUrl = "UClvucpj2qZ3OUM2not9YVpA",
            kind = CuratedChannelKind.CHANNEL_ID,
          ),
          CuratedTeacherChannel(
            title = "د. محمد عبد الجواد (الكيمياء)",
            subtitle = "مراجعات وحل بنوك الأسئلة والتدريبات",
            channelIdOrPlaylistUrl = "https://www.youtube.com/@magfullmark/videos",
            kind = CuratedChannelKind.CHANNEL_OR_PLAYLIST_URL,
          ),
        )
      "برمج" in norm || "حاسب" in norm || "computer" in norm ->
        listOf(
          CuratedTeacherChannel(
            title = "Elzero Web School - أسامة الزيرو",
            subtitle = "تعلم البرمجة والخوارزميات وعلوم الحاسب بالعربية",
            channelIdOrPlaylistUrl = "UCSNkfKl4cU-55Nm-ovsvOHQ",
            kind = CuratedChannelKind.CHANNEL_ID,
          ),
          CuratedTeacherChannel(
            title = "Codezilla - إسلام محفوظ",
            subtitle = "أساسيات البرمجة وبايثون وبناء المنطق البرمجي",
            channelIdOrPlaylistUrl = "UCveX_0uBOHVHbpV838OGXVA",
            kind = CuratedChannelKind.CHANNEL_ID,
          ),
        )
      "فرنس" in norm || "french" in norm ->
        listOf(
          CuratedTeacherChannel(
            title = "قناة الخطة التعليمية - شروحات اللغات",
            subtitle = "دروس ومراجعات منظمة لجميع المواد",
            channelIdOrPlaylistUrl = "https://www.youtube.com/@elkheta-seniors/videos",
            kind = CuratedChannelKind.CHANNEL_OR_PLAYLIST_URL,
          ),
          CuratedTeacherChannel(
            title = "بحث يوتيوب: شروحات اللغة الفرنسية للثانوية",
            subtitle = "القواعد والمواقف والإيميل والموضوعات",
            channelIdOrPlaylistUrl = "https://www.youtube.com/results?search_query=شرح+لغة+فرنسية+ثانوية+عامة+مصر",
            kind = CuratedChannelKind.SEARCH_QUERY,
          ),
        )
      "نفس" in norm || "فلسف" in norm ->
        listOf(
          CuratedTeacherChannel(
            title = "الخطة التعليمية - علم النفس والفلسفة",
            subtitle = "شروحات مفصلة للمفاهيم والنظريات التربوية والنفسية",
            channelIdOrPlaylistUrl = "https://www.youtube.com/@elkheta-seniors/videos",
            kind = CuratedChannelKind.CHANNEL_OR_PLAYLIST_URL,
          )
        )
      else ->
        listOf(
          CuratedTeacherChannel(
            title = "مدرستنا - وزارة التربية والتعليم",
            subtitle = "حلقات تعليمية مجانية لجميع المواد",
            channelIdOrPlaylistUrl = "UCnxju7_Ug6VbC6en6tBL6Aw",
            kind = CuratedChannelKind.CHANNEL_ID,
          ),
          CuratedTeacherChannel(
            title = "قناة الخطة التعليمية - شروحات مجانية",
            subtitle = "شروحات ومراجعات شاملة لمواد المرحلة الثانوية والبكالوريا",
            channelIdOrPlaylistUrl = "https://www.youtube.com/@elkheta-seniors/videos",
            kind = CuratedChannelKind.CHANNEL_OR_PLAYLIST_URL,
          ),
        )
    }
  }
}
