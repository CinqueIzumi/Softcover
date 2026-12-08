package nl.rhaydus.softcover.feature.onboarding.presentation.state

import kotlinx.coroutines.Job
import nl.rhaydus.toad.LocalVariables

internal data class LocalOnboardingVariables(
    val signInJob: Job? = null,
) : LocalVariables
