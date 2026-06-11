package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Project
import com.example.ui.theme.BorderGray
import com.example.ui.theme.CarbonGray
import com.example.ui.theme.DarculaPanel
import com.example.ui.theme.DimText
import com.example.ui.theme.HighContrastText
import com.example.ui.theme.PureBlack
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioGreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogicaIdeScreen(
    viewModel: ProjectViewModel,
    modifier: Modifier = Modifier
) {
    val projects by viewModel.allProjects.collectAsStateWithLifecycle()
    val selectedProject by viewModel.selectedProject.collectAsStateWithLifecycle()
    val editorText by viewModel.editorText.collectAsStateWithLifecycle()
    val projectName by viewModel.projectName.collectAsStateWithLifecycle()
    val consoleOutput by viewModel.consoleOutput.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showRenameProjectDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var newProjectNameInput by remember { mutableStateOf("") }
    var renameProjectNameInput by remember { mutableStateOf("") }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier
                    .width(310.dp)
                    .fillMaxHeight(),
                drawerContainerColor = CarbonGray,
                drawerTonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "ПРОВОДНИК: ТРАКТАТЫ",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = HighContrastText,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        ),
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Button(
                        onClick = {
                            newProjectNameInput = ""
                            showNewProjectDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioBlue,
                            contentColor = PureBlack
                        ),
                        shape = ShapeDefaults.ExtraSmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New system",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Новый трактат",
                            style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        )
                    }

                    HorizontalDivider(color = BorderGray, modifier = Modifier.padding(bottom = 16.dp))

                    Text(
                        text = "Логические базы",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = DimText,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // Project lists
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        if (projects.isEmpty()) {
                            Text(
                                text = "Нет сохраненных логических систем.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = DimText),
                                modifier = Modifier.padding(8.dp)
                            )
                        } else {
                            val explorerScroll = rememberScrollState()
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(explorerScroll)
                            ) {
                                projects.forEach { project ->
                                    val isSelected = selectedProject?.id == project.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (isSelected) DarculaPanel else Color.Transparent
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) BorderGray else Color.Transparent
                                            )
                                            .clickable {
                                                viewModel.selectProject(project)
                                                coroutineScope.launch { drawerState.close() }
                                            }
                                            .padding(vertical = 10.dp, horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.List,
                                            contentDescription = "Document symbol",
                                            tint = if (isSelected) StudioBlue else DimText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = project.name,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = if (isSelected) HighContrastText else DimText,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = BorderGray, modifier = Modifier.padding(vertical = 12.dp))

                    Text(
                        text = "Шаблоны аксиоматики",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = DimText,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    val presetScroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .verticalScroll(presetScroll)
                    ) {
                        PresetItem("Классические силлогизмы") {
                            viewModel.loadPreset(1)
                            coroutineScope.launch { drawerState.close() }
                        }
                        PresetItem("Пересечения классов (Эйлер)") {
                            viewModel.loadPreset(2)
                            coroutineScope.launch { drawerState.close() }
                        }
                        PresetItem("Конституционные исключения") {
                            viewModel.loadPreset(3)
                            coroutineScope.launch { drawerState.close() }
                        }
                        PresetItem("Родственные связи и транзитивность") {
                            viewModel.loadPreset(4)
                            coroutineScope.launch { drawerState.close() }
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "LOGICA РЕДАКТОР",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = HighContrastText,
                                    letterSpacing = 2.sp
                                )
                            )
                            selectedProject?.let {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable {
                                        renameProjectNameInput = it.name
                                        showRenameProjectDialog = true
                                    }
                                ) {
                                    Text(
                                        text = it.name,
                                        style = MaterialTheme.typography.labelSmall.copy(color = StudioBlue)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Rename file",
                                        tint = StudioBlue,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Explorer sidebar",
                                tint = HighContrastText
                            )
                        }
                    },
                    actions = {
                        selectedProject?.let {
                            IconButton(onClick = { showDeleteConfirmDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete logic suite",
                                    tint = Color.Red
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = PureBlack
                    ),
                    modifier = Modifier.border(width = 1.dp, color = BorderGray)
                )
            },
            containerColor = PureBlack,
            modifier = modifier
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Main Workspace Layout: Editor on top, Console on bottom
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxWidth()
                ) {
                    // Code editor tab bar selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CarbonGray)
                            .border(width = 1.dp, color = BorderGray)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "source.lgc",
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                color = StudioBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )

                        Text(
                            text = "UTF-8",
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                color = DimText,
                                fontSize = 10.sp
                            )
                        )
                    }

                    // IDE Text area with lines count
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(CarbonGray)
                    ) {
                        val editorScroll = rememberScrollState()

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(editorScroll)
                        ) {
                            // Precise Line Numbering gutter
                            CodeGutter(text = editorText)

                            // Clean basic input block
                            BasicTextField(
                                value = editorText,
                                onValueChange = { viewModel.onEditorTextChange(it) },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                textStyle = TextStyle(
                                    color = HighContrastText,
                                    fontSize = 14.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 22.sp
                                ),
                                cursorBrush = SolidColor(StudioBlue),
                                decorationBox = { innerTextField ->
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        if (editorText.isEmpty()) {
                                            Text(
                                                text = "# Введите логические посылки, определения классов,\n# хорновские правила вывода и ваши запросы.",
                                                style = TextStyle(
                                                    color = DimText,
                                                    fontSize = 14.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    lineHeight = 22.sp
                                                )
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                        }
                    }
                }

                // Split Compiler Control Toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarculaPanel)
                        .border(BorderStroke(1.dp, BorderGray))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "РАБОЧАЯ ОБЛАСТЬ",
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = DimText,
                            fontSize = 11.sp
                        )
                    )

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.runDeductiveEngine()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioGreen,
                            contentColor = PureBlack
                        ),
                        shape = ShapeDefaults.ExtraSmall,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Build code",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ЗАПУСТИТЬ ВЫВОД",
                            style = TextStyle(
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                    }
                }

                // Terminal Console Panel on bottom
                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CarbonGray)
                            .border(width = 1.dp, color = BorderGray)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "консоль : трассировка_дедукции",
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                color = HighContrastText,
                                fontSize = 11.sp
                            )
                        )

                        Text(
                            text = "насыщено",
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                color = StudioGreen,
                                fontSize = 10.sp
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(PureBlack)
                    ) {
                        val terminalScroll = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(terminalScroll)
                                .padding(12.dp)
                        ) {
                            if (consoleOutput.isEmpty()) {
                                Text(
                                    text = "Система готова.\nЗапишите аксиомы или выберите готовый шаблон, затем запустите вывод.",
                                    style = TextStyle(
                                        color = DimText,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    )
                                )
                            } else {
                                Text(
                                    text = consoleOutput,
                                    style = TextStyle(
                                        color = HighContrastText,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog: Create New logic system/project
    if (showNewProjectDialog) {
        AlertDialog(
            onDismissRequest = { showNewProjectDialog = false },
            title = {
                Text(
                    text = "СОЗДАТЬ ЛОГИЧЕСКУЮ СИСТЕМУ",
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = HighContrastText,
                        fontSize = 16.sp
                    )
                )
            },
            text = {
                Column {
                    Text(
                        text = "Укажите предметную область системы:",
                        style = TextStyle(color = DimText, fontSize = 12.sp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = newProjectNameInput,
                        onValueChange = { newProjectNameInput = it },
                        placeholder = { Text("например, Аксиомы Закона", style = TextStyle(color = DimText)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = HighContrastText,
                            unfocusedTextColor = HighContrastText,
                            focusedBorderColor = StudioBlue,
                            unfocusedBorderColor = BorderGray
                        ),
                        singleLine = true,
                        shape = ShapeDefaults.ExtraSmall,
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createNewProject(newProjectNameInput)
                        showNewProjectDialog = false
                    }
                ) {
                    Text("ОК", style = TextStyle(color = StudioBlue, fontWeight = FontWeight.Bold))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewProjectDialog = false }) {
                    Text("ОТМЕНА", style = TextStyle(color = DimText))
                }
            },
            containerColor = DarculaPanel
        )
    }

    // Dialog: Rename current system
    if (showRenameProjectDialog) {
        AlertDialog(
            onDismissRequest = { showRenameProjectDialog = false },
            title = {
                Text(
                    text = "ПЕРЕИМЕНОВАТЬ ТРАКТАТ",
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = HighContrastText,
                        fontSize = 16.sp
                    )
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = renameProjectNameInput,
                        onValueChange = { renameProjectNameInput = it },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = HighContrastText,
                            unfocusedTextColor = HighContrastText,
                            focusedBorderColor = StudioBlue,
                            unfocusedBorderColor = BorderGray
                        ),
                        shape = ShapeDefaults.ExtraSmall,
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateProjectName(renameProjectNameInput)
                        showRenameProjectDialog = false
                    }
                ) {
                    Text("СОХРАНИТЬ", style = TextStyle(color = StudioBlue, fontWeight = FontWeight.Bold))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameProjectDialog = false }) {
                    Text("ОТМЕНА", style = TextStyle(color = DimText))
                }
            },
            containerColor = DarculaPanel
        )
    }

    // Dialog: Delete confirmation
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = {
                Text(
                    text = "УДАЛИТЬ СИСТЕМУ",
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color.Red,
                        fontSize = 16.sp
                    )
                )
            },
            text = {
                Text(
                    text = "Вы уверены, что хотите безвозвратно удалить эту логическую систему? Данное действие математически необратимо.",
                    style = TextStyle(color = HighContrastText, fontSize = 14.sp)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCurrentProject()
                        showDeleteConfirmDialog = false
                    }
                ) {
                    Text("УДАЛИТЬ НАВСЕГДА", style = TextStyle(color = Color.Red, fontWeight = FontWeight.Bold))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("ОТМЕНА", style = TextStyle(color = DimText))
                }
            },
            containerColor = DarculaPanel
        )
    }
}

@Composable
fun PresetItem(
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 12.dp)
            .border(width = 1.dp, color = BorderGray)
            .background(DarculaPanel)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Load file symbol",
            tint = StudioGreen,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = HighContrastText
            )
        )
    }
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
fun CodeGutter(
    text: String,
    modifier: Modifier = Modifier
) {
    // Computes lines count
    val lineCount = remember(text) {
        val lines = text.split("\n").size
        maxOf(1, lines)
    }

    Column(
        modifier = modifier
            .background(PureBlack)
            .border(width = 1.dp, color = BorderGray)
            .width(42.dp)
            .fillMaxHeight()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        for (i in 1..lineCount) {
            Text(
                text = i.toString(),
                style = TextStyle(
                    color = DimText,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.End,
                    lineHeight = 22.sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
            )
        }
    }
}
