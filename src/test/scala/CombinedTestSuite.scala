import com.het.nagda._
import com.typesafe.config.{Config, ConfigFactory}
import org.apache.spark.sql.SparkSession
import org.deeplearning4j.nn.conf.NeuralNetConfiguration
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork
import org.deeplearning4j.util.ModelSerializer
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers._
import org.slf4j.{Logger, LoggerFactory}

import java.io.File

class CombinedTestSuite extends AnyFunSuite {
  private val logger: Logger = LoggerFactory.getLogger(getClass)
  // Test to ensure application.conf file is present in the resources
  test("Verify presence of application.conf") {
    val configFile = new File("src/main/resources/application.conf")
    assert(configFile.exists(), "application.conf file should be present in src/main/resources.")
  }

  // Test to check if output paths are properly loaded from the configuration
  test("Verify Output Paths from Config") {
    val config: Config = ConfigFactory.load()
    val slidingWindowOutputPath = config.getString("application.data.outputPathSlidingWindow")
    val finalModelPath = config.getString("application.data.finalmodelPath")

    assert(slidingWindowOutputPath.nonEmpty, "The sliding window output path should not be empty.")
    assert(finalModelPath.nonEmpty, "The model path should not be empty.")
  }

  // Test for successful SparkSession creation
  test("Ensure Spark Session Creation") {
    val spark = SparkSession.builder()
      .appName("Test Spark Session")
      .master("local[*]")
      .getOrCreate()

    assert(spark != null, "SparkSession should be successfully created.")
    spark.stop()
  }

  // Test to validate configuration loading and key existence
  test("Validate Config Load and Key Presence") {
    val config: Config = ConfigFactory.load()
    assert(config.hasPath("application.data.inputPathSlidingWindow"), "Config should include 'inputPathSlidingWindow'.")
    assert(config.hasPath("application.data.finalmodelPath"), "Config should include 'finalmodelPath'.")
    assert(config.hasPath("application.slidingWindow.windowSize"), "Config should include 'windowSize'.")
    assert(config.hasPath("application.training.batchSize"), "Config should include 'batchSize'.")
  }


  // Test for model serialization and deserialization
  test("Validate Model Serialization and Deserialization") {
    val model = new MultiLayerNetwork(
      new NeuralNetConfiguration.Builder()
        .list()
        .layer(0, new org.deeplearning4j.nn.conf.layers.DenseLayer.Builder()
          .nIn(10)
          .nOut(10)
          .activation(org.nd4j.linalg.activations.Activation.RELU)
          .build()
        )
        .layer(1, new org.deeplearning4j.nn.conf.layers.OutputLayer.Builder(org.nd4j.linalg.lossfunctions.LossFunctions.LossFunction.MSE)
          .nIn(10)
          .nOut(1)
          .activation(org.nd4j.linalg.activations.Activation.IDENTITY)
          .build()
        )
        .build()
    )
    model.init()
    logger.info("Saving the model to 'test_model.zip'.")
    ModelSerializer.writeModel(model, "test_model.zip", true)

    logger.info("Loading the model from 'test_model.zip'.")
    val loadedModel = ModelSerializer.restoreMultiLayerNetwork("test_model.zip")
    assert(loadedModel != null, "Loaded model should not be null.")
    logger.info("Model loaded successfully. Cleaning up test file.")
    new File("test_model.zip").delete() // Clean up
  }
  // Test for generating a sliding window dataset
  test("Create Sliding Window Dataset") {
    val spark = SparkSession.builder()
      .appName("Sliding Window Test")
      .master("local[*]")
      .getOrCreate()


    import spark.implicits._
    val data = Seq(
      TokenData("word1", 101, 10, Array(0.12, 0.23, 0.34)),
      TokenData("word2", 102, 15, Array(0.22, 0.33, 0.44)),
      TokenData("word3", 103, 20, Array(0.32, 0.43, 0.54)),
      TokenData("word4", 104, 25, Array(0.42, 0.53, 0.64)),
      TokenData("word5", 105, 30, Array(0.52, 0.63, 0.74)),
      TokenData("word6", 106, 35, Array(0.62, 0.73, 0.84))
    ).toDS()

    logger.info("Simulating sliding window dataset creation.")
    val slidingWindowDS = data.collect().sliding(4).map { window =>
      val inputArray = window.dropRight(1).toArray
      val target = window.last
      WindowedData(inputArray, target)
    }.toSeq.toDS()

    assert(slidingWindowDS.count() > 0, "The sliding window dataset should not be empty.")
    logger.info("Sliding window dataset created successfully.")
    spark.stop()
  }
}
