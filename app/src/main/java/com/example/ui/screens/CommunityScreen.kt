package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.community.AppSectionCategory
import com.example.community.BugCategory
import com.example.community.BugReport
import com.example.community.CommunityOpinion
import com.example.community.CommunityRatingSummary
import com.example.community.CommunityRepository
import com.example.community.CommunityStatus
import com.example.community.FeatureSuggestion
import com.example.community.GoogleAuthHelper
import com.example.community.GoogleSignInButton
import com.example.community.OpinionComment
import com.example.ui.components.CosmicBackground
import com.example.ui.components.DorryExpression
import com.example.ui.components.DorryMascot
import com.example.ui.components.GlowingGlassCard
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DoneEmerald
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueBright
import com.example.ui.theme.UrgentCoral
import com.example.update.UpdateNotifications
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(
  studentNameFallback: String,
  notificationsEnabled: Boolean,
  onBack: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val repository = remember(context) { CommunityRepository(context.applicationContext) }

  var user by remember { mutableStateOf<FirebaseUser?>(GoogleAuthHelper.currentUser()) }
  var isSigningIn by remember { mutableStateOf(false) }
  var isAdmin by remember { mutableStateOf(false) }
  var isLoading by remember { mutableStateOf(false) }
  var selectedTab by remember { mutableIntStateOf(0) } // 0=Ratings & Opinions, 1=Suggestions, 2=Bug Report, 3=Admin (only when verified)

  var ratingSummary by remember { mutableStateOf(CommunityRatingSummary()) }
  var opinions by remember { mutableStateOf<List<CommunityOpinion>>(emptyList()) }
  var hasMoreOpinions by remember { mutableStateOf(false) }
  var sortOpinionsByActivity by remember { mutableStateOf(false) }

  var suggestions by remember { mutableStateOf<List<FeatureSuggestion>>(emptyList()) }
  var hasMoreSuggestions by remember { mutableStateOf(false) }
  var votedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

  var myBugReports by remember { mutableStateOf<List<BugReport>>(emptyList()) }

  var showOpinionDialog by remember { mutableStateOf(false) }
  var showSuggestionDialog by remember { mutableStateOf(false) }
  var activeCommentsOpinion by remember { mutableStateOf<CommunityOpinion?>(null) }
  var reportTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) } // type, id, parentId

  val displayName = GoogleAuthHelper.privacySafeDisplayName(user, studentNameFallback)

  fun refreshAll() {
    if (user == null) return
    scope.launch {
      isLoading = true
      isAdmin = repository.checkIsAdmin()
      repository.fetchRatingsSummary().onSuccess { ratingSummary = it }
      repository.fetchOpinions(resetPagination = true, sortByActivity = sortOpinionsByActivity)
        .onSuccess {
          opinions = it.items
          hasMoreOpinions = it.hasMore
        }
      repository.fetchSuggestions(resetPagination = true, sortByVotes = true)
        .onSuccess {
          suggestions = it.items
          hasMoreSuggestions = it.hasMore
          votedIds = repository.fetchMyVotedSuggestionIds(it.items.map { s -> s.id })
        }
      repository.fetchMyBugReports().onSuccess { myBugReports = it }
      isLoading = false
    }
  }

  LaunchedEffect(Unit) {
    if (user == null) {
      val autoUser = GoogleAuthHelper.attemptAutoSignIn(context)
      if (autoUser != null) user = autoUser
    }
    if (user != null) {
      refreshAll()
    }
  }

  // Listen for status updates on the user's own items (quiet local notification if enabled)
  LaunchedEffect(user?.uid, notificationsEnabled) {
    if (user != null) {
      var seenInitial = false
      repository.observeMyStatusNotifications().collect { list ->
        if (seenInitial && notificationsEnabled) {
          val newestUnread = list.firstOrNull { !it.read }
          if (newestUnread != null) {
            UpdateNotifications.showCommunityStatusUpdate(context, newestUnread.title, newestUnread.message)
          }
        }
        seenInitial = true
      }
    }
  }

  // Dialogs
  if (showOpinionDialog) {
    var liked by remember { mutableStateOf("") }
    var disliked by remember { mutableStateOf("") }
    var improve by remember { mutableStateOf("") }
    var section by remember { mutableStateOf(AppSectionCategory.GENERAL.labelAr) }
    AlertDialog(
      onDismissRequest = { showOpinionDialog = false },
      title = { Text("شارك رأيك لتطوير دروسي") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AppSectionCategory.entries.forEach { cat ->
              FilterChip(selected = section == cat.labelAr, onClick = { section = cat.labelAr }, label = { Text(cat.labelAr) })
            }
          }
          OutlinedTextField(value = liked, onValueChange = { liked = it }, label = { Text("ما أعجبك") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = disliked, onValueChange = { disliked = it }, label = { Text("ما لم يعجبك") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = improve, onValueChange = { improve = it }, label = { Text("ما يحتاج تحسيناً") }, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          scope.launch {
            repository.postOpinion(displayName, liked, disliked, improve, section)
              .onSuccess {
                onShowMessage("تم نشر رأيك بنجاح، شكراً لمشاركتك!")
                showOpinionDialog = false
                refreshAll()
              }
              .onFailure { onShowMessage(it.localizedMessage ?: "تعذر النشر") }
          }
        }) { Text("نشر الرأي") }
      },
      dismissButton = { TextButton(onClick = { showOpinionDialog = false }) { Text("إلغاء") } },
    )
  }

  if (showSuggestionDialog) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var section by remember { mutableStateOf(AppSectionCategory.GENERAL.labelAr) }
    AlertDialog(
      onDismissRequest = { showSuggestionDialog = false },
      title = { Text("اقتراح ميزة جديدة") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AppSectionCategory.entries.forEach { cat ->
              FilterChip(selected = section == cat.labelAr, onClick = { section = cat.labelAr }, label = { Text(cat.labelAr) })
            }
          }
          OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الاقتراح") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("وصف مختصر للفكرة") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          scope.launch {
            repository.submitSuggestion(displayName, title, desc, section)
              .onSuccess {
                onShowMessage("تم إرسال اقتراحك للتصويت والمراجعة ✓")
                showSuggestionDialog = false
                refreshAll()
              }
              .onFailure { onShowMessage(it.localizedMessage ?: "تعذر إرسال الاقتراح") }
          }
        }) { Text("إرسال الاقتراح") }
      },
      dismissButton = { TextButton(onClick = { showSuggestionDialog = false }) { Text("إلغاء") } },
    )
  }

  activeCommentsOpinion?.let { opinion ->
    var comments by remember(opinion.id) { mutableStateOf<List<OpinionComment>>(emptyList()) }
    var newComment by remember { mutableStateOf("") }
    LaunchedEffect(opinion.id) {
      repository.fetchOpinionComments(opinion.id).onSuccess { comments = it }
    }
    AlertDialog(
      onDismissRequest = { activeCommentsOpinion = null },
      title = { Text("التعليقات (${opinion.commentsCount})") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (comments.isEmpty()) {
            Text("لا توجد تعليقات بعد. كن أول من يشارك.", style = MaterialTheme.typography.bodySmall)
          } else {
            comments.take(12).forEach { c ->
              Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(c.authorDisplayName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                  Text(c.text, style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }
          OutlinedTextField(
            value = newComment,
            onValueChange = { newComment = it },
            label = { Text("أضف تعليقاً...") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          scope.launch {
            repository.addOpinionComment(opinion.id, displayName, newComment)
              .onSuccess {
                newComment = ""
                repository.fetchOpinionComments(opinion.id).onSuccess { comments = it }
                refreshAll()
              }
              .onFailure { onShowMessage(it.localizedMessage ?: "تعذر إضافة التعليق") }
          }
        }) { Text("إرسال") }
      },
      dismissButton = { TextButton(onClick = { activeCommentsOpinion = null }) { Text("إغلاق") } },
    )
  }

  reportTarget?.let { (type, targetId, parentId) ->
    var reason by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { reportTarget = null },
      title = { Text("الإبلاغ عن محتوى غير لائق") },
      text = {
        OutlinedTextField(
          value = reason,
          onValueChange = { reason = it },
          label = { Text("سبب البلاغ") },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(onClick = {
          scope.launch {
            repository.submitAbuseReport(type, targetId, parentId, reason)
              .onSuccess {
                onShowMessage("تم استلام بلاغك وسيتم مراجعته من الإدارة.")
                reportTarget = null
              }
              .onFailure { onShowMessage(it.localizedMessage ?: "تعذر إرسال البلاغ") }
          }
        }) { Text("إرسال البلاغ") }
      },
      dismissButton = { TextButton(onClick = { reportTarget = null }) { Text("إلغاء") } },
    )
  }

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        TopAppBar(
          title = { Text("مجتمع دروسي", fontWeight = FontWeight.ExtraBold) },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("community_back"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
            }
          },
          actions = {
            if (user != null) {
              IconButton(
                onClick = ::refreshAll,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("community_refresh"),
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = "تحديث")
              }
              IconButton(
                onClick = {
                  scope.launch {
                    GoogleAuthHelper.signOut(context)
                    user = null
                    isAdmin = false
                    selectedTab = 0
                  }
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("community_signout"),
              ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "تسجيل الخروج")
              }
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        if (user == null) {
          Column(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Surface(
              shape = RoundedCornerShape(28.dp),
              color = Color.Transparent,
              border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier =
                  Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(DeepNavy, RoyalBlue)))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                DorryMascot(expression = DorryExpression.WELCOME, size = 92.dp)
                Text(
                  text = "مجتمع دروسي — رأيك يطوّرنا",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.ExtraBold,
                  color = Color.White,
                )
                Text(
                  text = "قيّم التطبيق، شارك رأيك، اقترح مزايا جديدة وصوّت عليها، أو أبلغ عن أي مشكلة مباشرة. خصوصيتك محفوظة ولا يظهر بريدك الإلكتروني أبداً.",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.88f),
                )
                Spacer(Modifier.height(4.dp))
                GoogleSignInButton(
                  loading = isSigningIn,
                  onClick = {
                    isSigningIn = true
                    scope.launch {
                      GoogleAuthHelper.signInWithGoogle(context)
                        .onSuccess { signedIn ->
                          user = signedIn
                          refreshAll()
                        }
                        .onFailure { onShowMessage(it.localizedMessage ?: "تعذر تسجيل الدخول") }
                      isSigningIn = false
                    }
                  },
                )
              }
            }
          }
        } else {
          Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
            val tabs =
              buildList {
                add("الآراء")
                add("الاقتراحات")
                add("إبلاغ")
                if (isAdmin) add("الإدارة")
              }
            if (selectedTab >= tabs.size) selectedTab = 0

            TabRow(
              selectedTabIndex = selectedTab,
              containerColor = Color.Transparent,
              contentColor = MaterialTheme.colorScheme.primary,
            ) {
              tabs.forEachIndexed { idx, title ->
                Tab(
                  selected = selectedTab == idx,
                  onClick = { selectedTab = idx },
                  text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal) },
                  modifier = Modifier.testTag("community_tab_$idx"),
                )
              }
            }

            if (isLoading && opinions.isEmpty() && suggestions.isEmpty()) {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
              }
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                when (selectedTab) {
                  0 -> {
                    item {
                      RatingEditorCard(
                        summary = ratingSummary,
                        onSaveRating = { stars, section, comment ->
                          scope.launch {
                            repository.submitOrUpdateRating(displayName, stars, section, comment)
                              .onSuccess {
                                onShowMessage("تم حفظ تقييمك بنجاح ✓")
                                repository.fetchRatingsSummary().onSuccess { ratingSummary = it }
                              }
                              .onFailure { onShowMessage(it.localizedMessage ?: "تعذر حفظ التقييم") }
                          }
                        },
                      )
                    }
                    item {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                          FilterChip(
                            selected = !sortOpinionsByActivity,
                            onClick = {
                              sortOpinionsByActivity = false
                              refreshAll()
                            },
                            label = { Text("الأحدث") },
                          )
                          FilterChip(
                            selected = sortOpinionsByActivity,
                            onClick = {
                              sortOpinionsByActivity = true
                              refreshAll()
                            },
                            label = { Text("الأكثر تفاعلاً") },
                          )
                        }
                        Button(
                          onClick = { showOpinionDialog = true },
                          shape = RoundedCornerShape(14.dp),
                          modifier = Modifier.testTag("add_opinion_button"),
                        ) {
                          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(Modifier.width(4.dp))
                          Text("أضف رأيك")
                        }
                      }
                    }
                    if (opinions.isEmpty()) {
                      item {
                        CommunityEmptyState(
                          title = "لا توجد آراء منشورة بعد",
                          subtitle = "شارك أول رأي لتساعدنا في تطوير دروسي.",
                        )
                      }
                    } else {
                      items(opinions, key = { it.id }) { op ->
                        OpinionCard(
                          opinion = op,
                          onLike = {
                            scope.launch {
                              repository.toggleOpinionLike(op.id)
                                .onSuccess { refreshAll() }
                                .onFailure { onShowMessage(it.localizedMessage ?: "تعذر التفاعل") }
                            }
                          },
                          onComments = { activeCommentsOpinion = op },
                          onReport = { reportTarget = Triple("OPINION", op.id, "") },
                        )
                      }
                      if (hasMoreOpinions) {
                        item {
                          OutlinedButton(
                            onClick = {
                              scope.launch {
                                repository.fetchOpinions(resetPagination = false, sortByActivity = sortOpinionsByActivity)
                                  .onSuccess {
                                    opinions = (opinions + it.items).distinctBy { o -> o.id }
                                    hasMoreOpinions = it.hasMore
                                  }
                              }
                            },
                            modifier = Modifier.fillMaxWidth(),
                          ) { Text("تحميل المزيد") }
                        }
                      }
                    }
                  }

                  1 -> {
                    item {
                      Button(
                        onClick = { showSuggestionDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_suggestion_button"),
                        shape = RoundedCornerShape(16.dp),
                      ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("اقترح ميزة جديدة", fontWeight = FontWeight.Bold)
                      }
                    }
                    if (suggestions.isEmpty()) {
                      item {
                        CommunityEmptyState(
                          title = "لا توجد اقتراحات بعد",
                          subtitle = "اقترح فكرة جديدة ليصوّت عليها الطلاب.",
                        )
                      }
                    } else {
                      items(suggestions, key = { it.id }) { s ->
                        SuggestionCard(
                          suggestion = s,
                          hasVoted = votedIds.contains(s.id),
                          onVote = {
                            scope.launch {
                              repository.toggleSuggestionVote(s.id)
                                .onSuccess { nowVoted ->
                                  votedIds = if (nowVoted) votedIds + s.id else votedIds - s.id
                                  refreshAll()
                                }
                                .onFailure { onShowMessage(it.localizedMessage ?: "تعذر التصويت") }
                            }
                          },
                          onReport = { reportTarget = Triple("SUGGESTION", s.id, "") },
                        )
                      }
                      if (hasMoreSuggestions) {
                        item {
                          OutlinedButton(
                            onClick = {
                              scope.launch {
                                repository.fetchSuggestions(resetPagination = false, sortByVotes = true)
                                  .onSuccess {
                                    suggestions = (suggestions + it.items).distinctBy { item -> item.id }
                                    hasMoreSuggestions = it.hasMore
                                  }
                              }
                            },
                            modifier = Modifier.fillMaxWidth(),
                          ) { Text("تحميل المزيد") }
                        }
                      }
                    }
                  }

                  2 -> {
                    item {
                      BugReportFormCard(
                        onSubmit = { category, description, includeDevice, attachmentNote ->
                          scope.launch {
                            repository.submitBugReport(category, description, includeDevice, attachmentNote)
                              .onSuccess { refCode ->
                                onShowMessage("تم استلام بلاغك برقم مرجعي: $refCode ✓")
                                repository.fetchMyBugReports().onSuccess { myBugReports = it }
                              }
                              .onFailure { onShowMessage(it.localizedMessage ?: "تعذر إرسال البلاغ") }
                          }
                        },
                      )
                    }
                    if (myBugReports.isNotEmpty()) {
                      item {
                        Text("بلاغاتي السابقة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                      }
                      items(myBugReports, key = { it.id }) { bug ->
                        Surface(
                          shape = RoundedCornerShape(18.dp),
                          color = MaterialTheme.colorScheme.surface,
                          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                          modifier = Modifier.fillMaxWidth(),
                        ) {
                          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                              Text("${bug.referenceCode} • ${bug.category}", fontWeight = FontWeight.Bold)
                              StatusPill(bug.statusEnum)
                            }
                            Text(bug.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (bug.adminReply.isNotBlank()) {
                              Text("رد الإدارة: ${bug.adminReply}", style = MaterialTheme.typography.labelMedium, color = RoyalBlueBright)
                            }
                          }
                        }
                      }
                    }
                  }

                  3 -> {
                    if (isAdmin) {
                      item {
                        CommunityAdminPanel(
                          repository = repository,
                          suggestions = suggestions,
                          opinions = opinions,
                          totalRatingsCount = ratingSummary.totalCount,
                          averageStars = ratingSummary.averageStars,
                          onRefreshAll = ::refreshAll,
                          onShowMessage = onShowMessage,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RatingEditorCard(
  summary: CommunityRatingSummary,
  onSaveRating: (stars: Int, section: String, comment: String) -> Unit,
) {
  var stars by remember(summary.myRating?.stars) { mutableIntStateOf(summary.myRating?.stars ?: 5) }
  var comment by remember(summary.myRating?.comment) { mutableStateOf(summary.myRating?.comment ?: "") }
  var section by remember(summary.myRating?.section) { mutableStateOf(summary.myRating?.section ?: AppSectionCategory.GENERAL.labelAr) }

  GlowingGlassCard(accentColor = GoldAccent) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text("تقييم التطبيق", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
          text = if (summary.totalCount > 0) "المتوسط ${String.format("%.1f", summary.averageStars)} / 5 (${summary.totalCount} تقييم)" else "كن أول من يقيّم دروسي",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (summary.myRating != null) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = DoneEmerald)
      }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      (1..5).forEach { value ->
        IconButton(
          onClick = { stars = value },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("rating_star_$value"),
        ) {
          Icon(
            imageVector = if (value <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
            contentDescription = "$value نجوم",
            tint = if (value <= stars) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(30.dp),
          )
        }
      }
    }
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      AppSectionCategory.entries.forEach { cat ->
        FilterChip(selected = section == cat.labelAr, onClick = { section = cat.labelAr }, label = { Text(cat.labelAr) })
      }
    }
    Spacer(Modifier.height(6.dp))
    OutlinedTextField(
      value = comment,
      onValueChange = { comment = it },
      label = { Text("تعليق اختياري") },
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    Button(
      onClick = { onSaveRating(stars, section, comment) },
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_rating_button"),
    ) {
      Text(if (summary.myRating == null) "إرسال التقييم" else "تحديث تقييمك")
    }
  }
}

@Composable
private fun OpinionCard(
  opinion: CommunityOpinion,
  onLike: () -> Unit,
  onComments: () -> Unit,
  onReport: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Box(
            modifier = Modifier.size(34.dp).clip(CircleShape).background(RoyalBlue),
            contentAlignment = Alignment.Center,
          ) {
            Text(opinion.authorDisplayName.firstOrNull()?.toString() ?: "ط", color = Color.White, fontWeight = FontWeight.Bold)
          }
          Column {
            Text(opinion.authorDisplayName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            Text(opinion.section, style = MaterialTheme.typography.labelSmall, color = RoyalBlueBright)
          }
        }
        IconButton(onClick = onReport, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Filled.Flag, contentDescription = "إبلاغ عن إساءة", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
      }
      if (opinion.likedText.isNotBlank()) Text("أعجبني: ${opinion.likedText}", style = MaterialTheme.typography.bodySmall)
      if (opinion.dislikedText.isNotBlank()) Text("لم يعجبني: ${opinion.dislikedText}", style = MaterialTheme.typography.bodySmall)
      if (opinion.improvementText.isNotBlank()) Text("مقترح تحسين: ${opinion.improvementText}", style = MaterialTheme.typography.bodySmall)
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onLike) {
          Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("${opinion.likesCount}")
        }
        TextButton(onClick = onComments) {
          Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("${opinion.commentsCount} تعليق")
        }
      }
    }
  }
}

@Composable
private fun SuggestionCard(
  suggestion: FeatureSuggestion,
  hasVoted: Boolean,
  onVote: () -> Unit,
  onReport: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, if (hasVoted) RoyalBlueBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(suggestion.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        StatusPill(suggestion.statusEnum)
      }
      Text(suggestion.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      if (suggestion.adminReply.isNotBlank()) {
        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
          Text(
            "رد الإدارة: ${suggestion.adminReply}",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        FilterChip(
          selected = hasVoted,
          onClick = onVote,
          leadingIcon = { Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp)) },
          label = { Text("${suggestion.votesCount} صوت") },
        )
        IconButton(onClick = onReport, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Filled.Flag, contentDescription = "إبلاغ", modifier = Modifier.size(18.dp))
        }
      }
    }
  }
}

@Composable
private fun BugReportFormCard(
  onSubmit: (category: String, description: String, includeDevice: Boolean, attachmentNote: String) -> Unit,
) {
  var category by remember { mutableStateOf(BugCategory.CRASH.labelAr) }
  var description by remember { mutableStateOf("") }
  var includeDevice by remember { mutableStateOf(true) }
  var pickedUri by remember { mutableStateOf<Uri?>(null) }

  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      pickedUri = uri
    }

  GlowingGlassCard(accentColor = UrgentCoral.copy(alpha = 0.7f)) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(Icons.Filled.BugReport, contentDescription = null, tint = UrgentCoral)
      Text("الإبلاغ عن مشكلة أو خطأ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    Spacer(Modifier.height(8.dp))
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      BugCategory.entries.forEach { cat ->
        FilterChip(selected = category == cat.labelAr, onClick = { category = cat.labelAr }, label = { Text(cat.labelAr) })
      }
    }
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
      value = description,
      onValueChange = { description = it },
      label = { Text("اشرح المشكلة وخطوات ظهورها") },
      minLines = 3,
      modifier = Modifier.fillMaxWidth().testTag("bug_description_input"),
    )
    Spacer(Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("إرفاق معلومات الجهاز والإصدار (لتسريع الحل)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
      Switch(checked = includeDevice, onCheckedChange = { includeDevice = it })
    }
    OutlinedButton(
      onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text(if (pickedUri != null) "تم اختيار صورة محلية (يُرسل وصفها فقط حالياً)" else "اختيار لقطة شاشة (اختياري)")
    }
    Spacer(Modifier.height(10.dp))
    Button(
      onClick = {
        val note = if (pickedUri != null) "مستخدم أرفق لقطة شاشة محلية" else ""
        onSubmit(category, description, includeDevice, note)
        description = ""
        pickedUri = null
      },
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_bug_button"),
      shape = RoundedCornerShape(14.dp),
    ) {
      Text("إرسال البلاغ", fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun StatusPill(status: CommunityStatus) {
  val color =
    when (status) {
      CommunityStatus.DONE -> DoneEmerald
      CommunityStatus.IN_PROGRESS -> RoyalBlueBright
      CommunityStatus.PLANNED -> GoldAccent
      CommunityStatus.REVIEWING -> Color(0xFF0284C7)
      CommunityStatus.WONT_FIX -> UrgentCoral
      CommunityStatus.NEW -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  Surface(
    shape = RoundedCornerShape(50),
    color = color.copy(alpha = 0.16f),
  ) {
    Text(
      text = status.labelAr,
      color = color,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun CommunityEmptyState(title: String, subtitle: String) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    DorryMascot(expression = DorryExpression.STUDYING, size = 72.dp)
    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}
