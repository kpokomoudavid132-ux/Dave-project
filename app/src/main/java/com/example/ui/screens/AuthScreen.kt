package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SchoolSettingsEntity
import com.example.ui.components.KpcLogoAvatar
import com.example.ui.theme.*
import com.example.ui.viewmodel.AuthUiState

private enum class AuthTab(val label: String) {
    LOGIN("Connexion"),
    REGISTER("Créer un compte"),
    RESET("Mot de passe")
}

@Composable
fun AuthScreen(
    authState: AuthUiState,
    settings: SchoolSettingsEntity,
    onLogin: (String, String) -> Unit,
    onRegisterParent: (String, String, String, String) -> Unit,
    onResetPassword: (String, String) -> Unit,
    onQuickDemoLogin: (String) -> Unit,
    onClearMessages: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(AuthTab.LOGIN) }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    // Institutional Header Card
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = KpcNavyDeep),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_kpc_hero_banner),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alpha = 0.35f,
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                KpcNavyDeep.copy(alpha = 0.85f),
                                                KpcNavyPrimary.copy(alpha = 0.94f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KpcLogoAvatar(logoUri = settings.logoUri, sizeDp = 74)
                                Text(
                                    text = "KPC CONNECT",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = KpcGoldBright
                                )
                                Text(
                                    text = settings.schoolName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "${settings.motto} • Boké, Guinée",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.82f)
                                )
                            }
                        }
                    }

                    // Tabs
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AuthTab.entries.forEachIndexed { idx, tab ->
                            SegmentedButton(
                                selected = selectedTab == tab,
                                onClick = {
                                    selectedTab = tab
                                    onClearMessages()
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, AuthTab.entries.size),
                                modifier = Modifier.testTag("auth_tab_${tab.name.lowercase()}")
                            ) {
                                Text(tab.label, maxLines = 1)
                            }
                        }
                    }

                    // Error / Info banner
                    AnimatedVisibility(visible = authState.errorMessage != null || authState.infoMessage != null) {
                        val isErr = authState.errorMessage != null
                        Surface(
                            color = if (isErr) MaterialTheme.colorScheme.errorContainer else KpcSuccessLight,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isErr) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircleOutline,
                                    contentDescription = null,
                                    tint = if (isErr) MaterialTheme.colorScheme.error else KpcSuccess
                                )
                                Text(
                                    text = authState.errorMessage ?: authState.infoMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isErr) MaterialTheme.colorScheme.onErrorContainer else Color(0xFF064E3B)
                                )
                            }
                        }
                    }

                    // Main Form Card
                    ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            when (selectedTab) {
                                AuthTab.LOGIN -> {
                                    Text(
                                        text = "Connexion sécurisée",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    OutlinedTextField(
                                        value = identifier,
                                        onValueChange = { identifier = it },
                                        label = { Text("E-mail ou numéro de téléphone") },
                                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("login_identifier_input")
                                    )
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = { Text("Mot de passe") },
                                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                        trailingIcon = {
                                            IconButton(onClick = { showPassword = !showPassword }) {
                                                Icon(
                                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = "Afficher ou masquer"
                                                )
                                            }
                                        },
                                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("login_password_input")
                                    )
                                    Button(
                                        onClick = { onLogin(identifier, password) },
                                        enabled = !authState.isLoading,
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("login_submit_button")
                                    ) {
                                        if (authState.isLoading) {
                                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        } else {
                                            Icon(Icons.Rounded.Login, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Se connecter à KPC CONNECT")
                                        }
                                    }
                                }

                                AuthTab.REGISTER -> {
                                    Text(
                                        text = "Nouveau compte Parent d'élève",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    OutlinedTextField(
                                        value = fullName,
                                        onValueChange = { fullName = it },
                                        label = { Text("Nom et prénom du parent") },
                                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("register_name_input")
                                    )
                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { email = it },
                                        label = { Text("Adresse e-mail") },
                                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("register_email_input")
                                    )
                                    OutlinedTextField(
                                        value = phone,
                                        onValueChange = { phone = it },
                                        label = { Text("Téléphone Guinée (ex: 622...)") },
                                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("register_phone_input")
                                    )
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = { Text("Mot de passe (min. 6 caractères)") },
                                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("register_password_input")
                                    )
                                    Button(
                                        onClick = { onRegisterParent(fullName, email, phone, password) },
                                        enabled = !authState.isLoading,
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("register_submit_button")
                                    ) {
                                        Text("Créer mon espace Parent")
                                    }
                                }

                                AuthTab.RESET -> {
                                    Text(
                                        text = "Récupération de mot de passe",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = "Saisissez votre e-mail ou téléphone enregistré pour définir un nouveau mot de passe.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = identifier,
                                        onValueChange = { identifier = it },
                                        label = { Text("E-mail ou téléphone du compte") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = { Text("Nouveau mot de passe") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = { onResetPassword(identifier, password) },
                                        enabled = !authState.isLoading,
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("reset_password_button")
                                    ) {
                                        Text("Réinitialiser le mot de passe")
                                    }
                                }
                            }
                        }
                    }

                    // Clearly Labeled Demo Sandbox Access
                    ElevatedCard(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Science, contentDescription = null, tint = KpcGoldRich)
                                Text(
                                    text = "Accès rapide Démonstration (Données fictives)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "Testez les 5 rôles KPC CONNECT en environnement de démonstration isolé des paiements réels :",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val demoProfiles = listOf(
                                Triple("u_parent_1", "Parent d'élève (Condé)", Icons.Rounded.FamilyRestroom),
                                Triple("u_compta", "Comptabilité (611928352)", Icons.Rounded.AccountBalance),
                                Triple("u_admin", "Administrateur Principal", Icons.Rounded.AdminPanelSettings),
                                Triple("u_dir", "Direction Pédagogique", Icons.Rounded.School),
                                Triple("u_sec", "Secrétariat Scolaire", Icons.Rounded.AssignmentInd)
                            )
                            demoProfiles.forEach { (uid, label, icon) ->
                                OutlinedButton(
                                    onClick = { onQuickDemoLogin(uid) },
                                    modifier = Modifier.fillMaxWidth().testTag("demo_login_$uid"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(label, modifier = Modifier.weight(1f))
                                    Icon(Icons.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
