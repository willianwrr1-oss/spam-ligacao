package com.willian.escudo

import androidx.core.content.FileProvider

/**
 * FileProvider próprio só para entregar o APK baixado ao instalador do Android.
 * Subclasse vazia, com authority própria (${applicationId}.updates), para não colidir com outros providers.
 */
class UpdateFileProvider : FileProvider()
