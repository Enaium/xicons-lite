package cn.enaium.xicons.lite.task

import org.gradle.api.tasks.CacheableTask

/** Swing variant of the Java icon generator. */
@CacheableTask
abstract class GenerateSwingIconsTask : GenerateJavaIconsTask()
