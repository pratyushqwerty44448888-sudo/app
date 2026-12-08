package com.example.config

object AppConfig {
  const val NEON_CONNECTION_STRING =
    "postgresql://neondb_owner:npg_hEU3LIOv4XHi@ep-dawn-frog-b3nq894i-pooler.c-4.ap-southeast-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require"

  const val NEON_SQL_ENDPOINT =
    "https://ep-dawn-frog-b3nq894i-pooler.c-4.ap-southeast-1.aws.neon.tech/sql"

  const val CLOUDINARY_CLOUD_NAME = "jgodmfwc"
  const val CLOUDINARY_UPLOAD_PRESET = "insta preset"
  const val CLOUDINARY_UPLOAD_ENDPOINT =
    "https://api.cloudinary.com/v1_1/jgodmfwc/image/upload"
}
