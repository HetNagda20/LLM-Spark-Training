package com.het.nagda
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator
import java.lang.management.ManagementFactory
import scala.jdk.CollectionConverters._
import org.nd4j.linalg.learning.config.IUpdater
import org.slf4j.{Logger, LoggerFactory}

object ReportGenerator {
  // Logger instance
  val logger: Logger = LoggerFactory.getLogger(getClass)

  def genReport(model: MultiLayerNetwork, dataSetIterator: DataSetIterator, epochTime: Long): Unit = {
    logger.info("=== Training Report ===")

    // Training Loss
    try {
      logger.info(s"Final Training Loss: ${model.score()}")
    } catch {
      case e: Exception =>
        logger.error(s"Error retrieving final training loss: ${e.getMessage}", e)
    }

    // Gradient statistics placeholder
    logger.info("Collecting gradient statistics...")
    logger.info("Gradient statistics collection not yet implemented.")

    // Learning Rate Extraction
    val learningRates = model.getLayerWiseConfigurations.getConfs.asScala.map { layerConf =>
      val layer = layerConf.getLayer
      if (layer != null && layer.isInstanceOf[org.deeplearning4j.nn.conf.layers.BaseLayer]) {
        val baseLayer = layer.asInstanceOf[org.deeplearning4j.nn.conf.layers.BaseLayer]
        baseLayer.getIUpdater match {
          case updater: IUpdater =>
            val iteration = model.getLayerWiseConfigurations.getIterationCount
            val epoch = model.getLayerWiseConfigurations.getEpochCount
            s"Learning Rate: ${updater.getLearningRate(iteration, epoch)}"
          case _ => s"Learning rate not available for layer type: ${layer.getClass.getSimpleName}"
        }
      } else {
        "Layer configuration not found or not a BaseLayer"
      }
    }

    // Print learning rates for each layer
    learningRates.zipWithIndex.foreach { case (lr, idx) =>
      logger.info(s"Layer $idx: $lr")
    }

    // Memory Usage Logging
    val memoryMXBean = ManagementFactory.getMemoryMXBean
    val heapMemoryUsage = memoryMXBean.getHeapMemoryUsage
    logger.info(s"Heap Memory Used: ${heapMemoryUsage.getUsed / (1024 * 1024)} MB")

    // Time per epoch
    logger.info(s"Time taken for training: ${epochTime} ms")
  }
}