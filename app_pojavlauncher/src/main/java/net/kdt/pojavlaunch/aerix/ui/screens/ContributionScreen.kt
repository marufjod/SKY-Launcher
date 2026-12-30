package net.kdt.pojavlaunch.aerix.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.kdt.pojavlaunch.R
import net.kdt.pojavlaunch.aerix.components.AerixGhostButton
import net.kdt.pojavlaunch.aerix.components.GlassPanel
import net.kdt.pojavlaunch.aerix.components.MetaPill
import net.kdt.pojavlaunch.aerix.theme.AerixLayoutDefaults
import net.kdt.pojavlaunch.aerix.theme.AerixRadii
import net.kdt.pojavlaunch.aerix.theme.AerixSpacing
import net.kdt.pojavlaunch.aerix.theme.AerixSurface
import net.kdt.pojavlaunch.sky.SkyBrandConfig

/** One member of the team, as the Team / Contribution page shows them. */
data class ContributionMember(
    val id: String,
    val name: String,
    val role: String,
    val title: String,
    val website: String,
    val roleColor: Color,
    @DrawableRes val logoRes: Int,
    val duties: List<String>
)

object AerixContribution {
    val members: List<ContributionMember>
        get() {
            val cfg = SkyBrandConfig.current
            val primary = cfg.primaryAccentColor
            val secondary = cfg.secondaryAccentColor
            val list = ArrayList<ContributionMember>(2)
            list.add(
                ContributionMember(
                    id = "owner",
                    name = cfg.ownerName.ifBlank { "${cfg.launcherName} Team" },
                    role = cfg.ownerRole.ifBlank { "Developer / Owner" },
                    title = cfg.ownerRole.ifBlank { "Developer / Owner" },
                    website = cfg.ownerUrl.ifBlank { cfg.websiteUrl },
                    roleColor = primary,
                    logoRes = R.drawable.sky_developer_owner,
                    duties = listOf(
                        "Owner and maintainer of ${cfg.launcherName}.",
                        "Manages branding, theme, Discord Rich Presence, and launcher updates."
                    )
                )
            )
            if (cfg.coOwnerName.isNotBlank()) {
                list.add(
                    ContributionMember(
                        id = "co-owner",
                        name = cfg.coOwnerName,
                        role = cfg.coOwnerRole.ifBlank { "Co-owner" },
                        title = cfg.coOwnerRole.ifBlank { "Co-owner" },
                        website = cfg.coOwnerUrl,
                        roleColor = secondary,
                        logoRes = R.drawable.sky_idea_coowner,
                        duties = listOf(
                            "Co-owner of ${cfg.launcherName}.",
                            "Helps guide features, design, and community direction."
                        )
                    )
                )
            }
            return list
        }

    fun byId(id: String?): ContributionMember? = members.firstOrNull { it.id == id }

    /** The member whose page is open; cleared whenever the Contribution page is shown. */
    var openedId by mutableStateOf<String?>(null)
}

@Composable
fun ContributionScreen(onOpen: (ContributionMember) -> Unit) {
    val cfg = SkyBrandConfig.current
    AerixPage(
        title = "${cfg.launcherName} Team",
        subtitle = "Project maintainers and open-source credits"
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AerixSpacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AerixSpacing.smPlus),
                verticalAlignment = Alignment.Top
            ) {
                AerixContribution.members.forEach { member ->
                    MemberColumn(
                        member = member,
                        circleSize = 84.dp,
                        modifier = Modifier.weight(1f),
                        cardModifier = Modifier.fillMaxWidth(),
                        onOpen = onOpen
                    )
                }
            }
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AerixSpacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    net.kdt.pojavlaunch.sky.SkyBrandLogoImage(
                        fallbackRes = R.drawable.sky_app_logo,
                        contentDescription = cfg.launcherName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(AerixSpacing.xs)) {
                        Text(
                            text = cfg.launcherName,
                            color = AerixSurface.textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = stringResource(R.string.aerix_about_credits),
                            color = AerixSurface.textSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberColumn(
    member: ContributionMember,
    circleSize: Dp,
    modifier: Modifier = Modifier,
    cardModifier: Modifier = Modifier,
    onOpen: (ContributionMember) -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AerixSpacing.sm)
    ) {
        MemberLogo(member = member, size = circleSize, onClick = { onOpen(member) })
        MemberCard(member = member, modifier = cardModifier)
    }
}

@Composable
private fun MemberLogo(member: ContributionMember, size: Dp, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(AerixSurface.panelRaised)
            .border(2.dp, member.roleColor.copy(alpha = 0.85f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(3.dp)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(member.logoRes),
            contentDescription = "${member.name}, ${member.role}",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        )
    }
}

@Composable
private fun MemberCard(member: ContributionMember, modifier: Modifier = Modifier) {
    GlassPanel(
        modifier = modifier,
        radius = AerixRadii.cardLarge,
        tint = member.roleColor,
        strength = 0.6f,
        contentPadding = AerixSpacing.smPlus
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AerixSpacing.xxs)
        ) {
            Text(
                text = member.role,
                color = member.roleColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = member.name,
                color = AerixSurface.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = member.title,
                color = AerixSurface.textSecondary,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ContributionDetailScreen(member: ContributionMember, onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val cfg = SkyBrandConfig.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(AerixLayoutDefaults.pagePadding()),
        verticalArrangement = Arrangement.spacedBy(AerixSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AerixSpacing.smPlus)
        ) {
            AerixGhostButton(text = "Back", iconRes = null, onClick = onBack)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.name,
                    color = AerixSurface.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${member.role} \u00B7 ${member.title}",
                    color = AerixSurface.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(AerixSurface.panelRaised)
                    .border(2.dp, member.roleColor.copy(alpha = 0.85f), CircleShape)
                    .padding(2.dp)
                    .clip(CircleShape)
            ) {
                Image(
                    painter = painterResource(member.logoRes),
                    contentDescription = member.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AerixSpacing.md)
        ) {
            GlassPanel(
                modifier = Modifier.fillMaxWidth(),
                radius = AerixRadii.cardLarge,
                tint = member.roleColor,
                strength = 0.75f,
                contentPadding = AerixSpacing.lgPlus
            ) {
                MetaPill(text = member.role.uppercase())
                Text(
                    text = member.title,
                    color = AerixSurface.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Role in ${cfg.launcherName}",
                    color = AerixSurface.textSecondary,
                    fontSize = 11.sp
                )
                if (SkyBrandConfig.isSafeHttpUrl(member.website)) {
                    Text(
                        text = "Visit Website ↗",
                        color = member.roleColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(AerixRadii.cardSmall))
                            .clickable { runCatching { uriHandler.openUri(member.website) } }
                            .padding(vertical = AerixSpacing.sm)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(AerixSpacing.sm)) {
                member.duties.forEach { duty ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(AerixRadii.cardSmall))
                            .background(AerixSurface.panel.copy(alpha = 0.38f))
                            .border(
                                AerixSpacing.hairline,
                                AerixSurface.borderSoft,
                                RoundedCornerShape(AerixRadii.cardSmall)
                            )
                            .padding(horizontal = AerixSpacing.md, vertical = AerixSpacing.smPlus),
                        horizontalArrangement = Arrangement.spacedBy(AerixSpacing.smPlus),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = AerixSpacing.xsPlus)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(member.roleColor)
                        )
                        Text(
                            text = duty,
                            color = AerixSurface.textSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
