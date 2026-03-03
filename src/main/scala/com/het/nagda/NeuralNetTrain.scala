package com.het.nagda

import com.typesafe.config.{Config, ConfigFactory}
import org.apache.spark.SparkConf
import org.apache.spark.api.java.{JavaRDD, JavaSparkContext}
import org.apache.spark.sql.SparkSession
import org.deeplearning4j.nn.conf.NeuralNetConfiguration
import org.deeplearning4j.nn.conf.layers.{DenseLayer, OutputLayer}
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork
import org.deeplearning4j.optimize.listeners.ScoreIterationListener
import org.deeplearning4j.spark.api.TrainingMaster
import org.deeplearning4j.spark.impl.multilayer.SparkDl4jMultiLayer
import org.deeplearning4j.spark.impl.paramavg.ParameterAveragingTrainingMaster
import org.deeplearning4j.util.ModelSerializer
import org.nd4j.linalg.activations.Activation
import org.nd4j.linalg.dataset.DataSet
import org.nd4j.linalg.factory.Nd4j
import org.nd4j.linalg.learning.config.Adam
import org.nd4j.linalg.lossfunctions.LossFunctions
import org.slf4j.{Logger, LoggerFactory}

import scala.collection.JavaConverters._

object NeuralNetTrain {
  // Logger for tracking progress and issues
  val logger: Logger = LoggerFactory.getLogger(getClass)

  /**
   * Trains a neural network model using Spark and saves the trained model to disk.
   * @param inputPath Path to the training data.
   * @param modelPath Path to save the trained model.
   */
  def MainNeuralNetTrain(inputPath: String, modelPath: String): Unit = {
    logger.info("Initializing Spark configuration and context.")

    // Load configurations from application.conf
    val config: Config = ConfigFactory.load()
    val seed = config.getInt("application.neuralNetwork.seed")
    val learningRate = config.getDouble("application.neuralNetwork.updater.learningRate")
    val batchSize = config.getInt("application.neuralNetwork.batchSizePerWorker")
    val averagingFrequency = config.getInt("application.neuralNetwork.averagingFrequency")
    val workerPrefetchNumBatches = config.getInt("application.neuralNetwork.workerPrefetchNumBatches")

    // Set up Spark
    val sparkConf = new SparkConf()
      .setAppName("Distributed Neural Network Training")
      .setMaster("local[*]") // Adjust for your cluster setup
    val sc = new JavaSparkContext(sparkConf)
    val spark = SparkSession.builder().config(sparkConf).getOrCreate()

    import spark.implicits._

    try {
      logger.info(s"Loading training data from: $inputPath")
      val slidingWindowDF = spark.read.parquet(inputPath).as[WindowedData]

      logger.info("Converting DataFrame to RDD.")
      val trainingData = slidingWindowDF.collect().map { windowedData =>
        val inputs = windowedData.input.flatMap(_.embeddedVector).toArray
        val labels = windowedData.target.embeddedVector.toArray
        new DataSet(Nd4j.create(inputs, Array(1, inputs.length)), Nd4j.create(labels, Array(1, labels.length)))
      }.toList

      val rddData: JavaRDD[DataSet] = sc.parallelize(trainingData)
      logger.info("Data conversion to RDD completed.")

      logger.info("Configuring the neural network model.")
      val conf = new NeuralNetConfiguration.Builder()
        .seed(seed)
        .updater(new Adam(learningRate))
        .list()
        .layer(0, new DenseLayer.Builder()
          .nIn(trainingData.head.getFeatures.size(1))
          .nOut(100)
          .activation(Activation.RELU)
          .build())
        .layer(1, new OutputLayer.Builder(LossFunctions.LossFunction.MSE)
          .nIn(100)
          .nOut(trainingData.head.getLabels.size(1))
          .activation(Activation.IDENTITY)
          .build())
        .build()

      val model = new MultiLayerNetwork(conf)
      model.init()
      model.setListeners(new ScoreIterationListener(10))
      logger.info("Model initialized with training listener.")

      logger.info("Setting up distributed training.")
      val trainingMaster: TrainingMaster[_, _] = new ParameterAveragingTrainingMaster.Builder(batchSize)
        .batchSizePerWorker(batchSize)
        .averagingFrequency(averagingFrequency)
        .workerPrefetchNumBatches(workerPrefetchNumBatches)
        .build()

      logger.info("Creating distributed Spark model for training.")
      val sparkModel = new SparkDl4jMultiLayer(sc, model, trainingMaster)

      logger.info("Starting model training...")
      sparkModel.fit(rddData)
      logger.info("Training completed successfully.")

      logger.info(s"Saving trained model to: $modelPath")
      ModelSerializer.writeModel(sparkModel.getNetwork, modelPath, true)
      logger.info("Model saved successfully.")
    } catch {
      case e: Exception =>
        logger.error("An error occurred during training.", e)
        throw e
    } finally {
      logger.info("Stopping Spark context.")
      sc.stop()
      spark.stop()
    }
  }
}
