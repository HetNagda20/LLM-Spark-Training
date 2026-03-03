package com.het.nagda

import com.typesafe.config.{Config, ConfigFactory}
import org.apache.spark.sql.{Dataset, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

object SlidingWindow {
  // Logger for tracking progress and potential issues
  val logger: Logger = LoggerFactory.getLogger(getClass)

  /**
   * Processes input data to create a sliding window dataset and saves it as a parquet file.
   * @param inputPath Path to the input CSV data.
   * @param outputPath Path to save the sliding window dataset.
   */
  def MainSlidingWindow(inputPath: String, outputPath: String): Unit = {
    logger.info("Starting the Spark session for sliding window generation.")

    // Load configuration settings
    val config: Config = ConfigFactory.load()
    val windowSize = config.getInt("application.slidingWindow.windowSize")
    val compressionType = config.getString("application.slidingWindow.parquetCompression")

    val spark = SparkSession.builder()
      .appName("Sliding Window Dataset Generation")
      .master("local[*]") // Adjust as needed for the deployment environment
      .getOrCreate()

    import spark.implicits._

    logger.info(s"Reading input data from: $inputPath")
    val tokenDF = spark.read
      .option("header", "true")
      .csv(inputPath)
      .map(row => {
        val token = row.getString(0)
        val tokenId = row.getString(1).trim.toInt
        val frequency = row.getString(2).trim.toInt
        val embeddedVector = row.getString(3).split(",").map(_.toDouble)
        TokenData(token, tokenId, frequency, embeddedVector)
      }).toDF()

    logger.info("Input data successfully loaded. Creating the sliding window dataset.")
    val tokenDataSeq: Seq[TokenData] = tokenDF.as[TokenData].collect()

    logger.debug(s"Total records read: ${tokenDataSeq.length}")
    logger.info("Generating sliding window structures from the input data.")
    val slidingWindowDS: Dataset[WindowedData] = tokenDataSeq.sliding(windowSize).collect {
      case window if window.length == windowSize =>
        val inputArray = window.dropRight(1).toArray
        val target = window.last
        WindowedData(inputArray, target)
    }.toSeq.toDS()

    logger.info("Sliding window dataset generation complete. Writing to output path.")
    slidingWindowDS.write
      .option("parquet.compression", compressionType)
      .parquet(outputPath)

    logger.info(s"Sliding window dataset saved successfully to: $outputPath")
    spark.stop()
    logger.info("Spark session closed. Process completed.")
  }
}
