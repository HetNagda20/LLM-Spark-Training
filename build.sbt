ThisBuild / version := "0.1.0-SNAPSHOT"

ThisBuild / scalaVersion := "2.12.13"

lazy val root = (project in file("."))
  .settings(
    name := "CS441_HW2"
  )
// Add sbt-assembly plugin settings
assemblyOption in assembly := (assemblyOption in assembly).value.copy(includeScala = true)
javaOptions += "-Djava.library.path=/usr/local/lib:/usr/lib:/usr/java/packages/lib/amd64"

// Spark, Hadoop, and other dependencies
libraryDependencies ++= Seq(
  "org.apache.spark" %% "spark-core" % "3.5.3",
  "org.apache.spark" %% "spark-sql" % "3.5.3",
  "org.apache.spark" %% "spark-mllib" % "3.5.3",
  "org.apache.hadoop" % "hadoop-client" % "3.3.6",
  "org.apache.hadoop" % "hadoop-common" % "3.3.6",
  "org.apache.hadoop" % "hadoop-mapreduce-client-core" % "3.3.6",
  "org.apache.hadoop" % "hadoop-mapreduce-client-jobclient" % "3.3.6",
  "org.tensorflow" % "tensorflow" % "1.15.0",
  "org.slf4j" % "slf4j-api" % "2.0.12",
  "com.typesafe" % "config" % "1.4.3",
  "com.knuddels" % "jtokkit" % "1.1.0",
  "org.nd4j" % "nd4j-api" % "1.0.0-beta7",
  "org.nd4j" % "nd4j-native-platform" % "1.0.0-beta7",
  "org.deeplearning4j" % "deeplearning4j-core" % "1.0.0-beta7",
  "org.deeplearning4j" % "deeplearning4j-nlp" % "1.0.0-beta7"
)

libraryDependencies ++= Seq(
  // "org.deeplearning4j" % "deeplearning4j-spark_2.12" % "1.0.0-beta7",
  "org.deeplearning4j" % "dl4j-spark_2.12" % "1.0.0-beta7",
)
libraryDependencies += "org.nd4j" % "nd4j-native-platform" % "1.0.0-beta7"
libraryDependencies += "org.datavec" % "datavec-api" % "1.0.0-beta7"




dependencyOverrides += "org.apache.hadoop.thirdparty" % "hadoop-shaded-protobuf_3" % "21.0"

libraryDependencies ++= Seq(
  "org.scalatest" %% "scalatest" % "3.2.15" % Test,
  "org.mockito" %% "mockito-scala" % "1.17.12" % Test,
  "cglib" % "cglib-nodep" % "3.3.0" % Test,
  "ch.qos.logback" % "logback-classic" % "1.2.10" % Test
)

assembly / assemblyMergeStrategy := {
  // Discard various LICENSE and META-INF files
  case PathList("META-INF", "LICENSE") => MergeStrategy.discard
  case PathList("META-INF", "License") => MergeStrategy.discard
  case PathList("META-INF", "LICENSE.txt") => MergeStrategy.discard
  case PathList("META-INF", "LICENSE.TXT") => MergeStrategy.discard
  case PathList("META-INF", "license.txt") => MergeStrategy.discard
  case PathList("module-info.class") => MergeStrategy.discard

  // Handle specific files
  case PathList("META-INF", "io.netty.versions.properties") => MergeStrategy.first
  case PathList("reference.conf") => MergeStrategy.concat

  // Handle services and MANIFEST files within META-INF
  case PathList("META-INF", xs @ _*) =>
    xs match {
      case "MANIFEST.MF" :: Nil => MergeStrategy.discard
      case "services" :: _ => MergeStrategy.concat
      case _ => MergeStrategy.discard
    }

  // Handle specific packages and file extensions
  case PathList("META-INF", "services", xs @ _*) => MergeStrategy.concat
  case PathList("javax", "xml", xs @ _*) => MergeStrategy.first
  case PathList("com", "fasterxml", xs @ _*) => MergeStrategy.first

  // Handle files based on their extensions
  case PathList(ps @ _*) if ps.last endsWith ".class" => MergeStrategy.first
  case PathList(ps @ _*) if ps.last endsWith ".html" => MergeStrategy.rename
  case x if x.endsWith(".proto") => MergeStrategy.rename

  // Discard files containing "hadoop"
  case x if x.contains("hadoop") => MergeStrategy.discard

  // Default to keeping the first occurrence
  case _ => MergeStrategy.first
}

// Specify the repository for Spark dependencies
resolvers ++= Seq(
  "Apache Repository" at "https://repo1.maven.org/maven2/",
  "Spark Packages Repo" at "https://repos.spark-packages.org/",
  "Confluent" at "https://packages.confluent.io/maven/",
  "Sonatype OSS" at "https://oss.sonatype.org/content/repositories/releases/",
  "Typesafe Repository" at "https://repo.typesafe.com/typesafe/releases/",
  "jitpack" at "https://jitpack.io",
  "Deeplearning4j Repository" at "https://oss.sonatype.org/content/repositories/snapshots/",
  "Sonatype Snapshots" at "https://oss.sonatype.org/content/repositories/snapshots/"
)
