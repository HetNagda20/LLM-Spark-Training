package com.het.nagda

import com.typesafe.config.{Config, ConfigFactory}
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork
import org.deeplearning4j.util.ModelSerializer
import org.slf4j.{Logger, LoggerFactory}

object CombinedClass {
  // Logger for tracking progress and errors
  val logger: Logger = LoggerFactory.getLogger(getClass)

  def main(args: Array[String]): Unit = {
    // Load configuration from application.conf
    val config: Config = ConfigFactory.load()
    val dataConfig = config.getConfig("application.data")

    // Determine input/output paths from CLI arguments or configuration file
    val inputPathSlidingWindow = if (args.nonEmpty) args(0) else dataConfig.getString("inputPathSlidingWindow ")
    val outputPathSlidingWindow = if (args.length > 1) args(1) else dataConfig.getString("outputPathSlidingWindow")
    val finalmodelPath = if (args.length > 2) args(2) else dataConfig.getString("finalmodelPath")

    // Step 1: Execute Sliding Window generation on the previous vector embedding output
    logger.info("Starting the Sliding Window generation process...")
    try {
      SlidingWindow.MainSlidingWindow(inputPathSlidingWindow, outputPathSlidingWindow)
      logger.info("Sliding Window generation completed successfully.")
    } catch {
      case e: Exception =>
        logger.error("Error occurred during Sliding Window generation.", e)
        sys.exit(1)
    }

    // Step 2: Train the neural network and save the model
    logger.info("Initiating Neural Network Training...")
    try {
      val startTime = System.currentTimeMillis()
      NeuralNetTrain.MainNeuralNetTrain(outputPathSlidingWindow, finalmodelPath)
      val endTime = System.currentTimeMillis()
      logger.info("Neural Network Training completed successfully.")

      // Step 3: Load the trained model from disk
      logger.info("Loading the trained model from disk...")
      val model: MultiLayerNetwork = ModelSerializer.restoreMultiLayerNetwork(finalmodelPath)

      // Step 4: Generate a report of the training process
      logger.info("Generating the training report...")
      ReportGenerator.genReport(model, null, endTime - startTime) // Replace `null` with appropriate data if needed
      logger.info("Training report generated successfully.")

    } catch {
      case e: Exception =>
        logger.error("An error occurred during Neural Network Training.", e)
        sys.exit(1)
    }
  }
}
