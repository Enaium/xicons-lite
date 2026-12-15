package cn.enaium.xicons.lite.task

import org.gradle.api.tasks.CacheableTask

/** JavaFX variant of the Java icon generator. */
@CacheableTask
abstract class GenerateJfxIconsTask : GenerateJavaIconsTask()
