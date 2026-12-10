-- script sql server tham khao cho bt_spring_security_7
IF DB_ID(N'bt_spring_security_7') IS NULL
    CREATE DATABASE bt_spring_security_7;
GO
USE bt_spring_security_7;
GO

IF OBJECT_ID(N'roles', N'U') IS NULL
CREATE TABLE roles (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    name NVARCHAR(30) NOT NULL UNIQUE
);
GO

IF OBJECT_ID(N'users', N'U') IS NULL
CREATE TABLE users (
    id INT IDENTITY(1,1) PRIMARY KEY,
    email NVARCHAR(150) NULL,
    username NVARCHAR(50) NOT NULL UNIQUE,
    fullname NVARCHAR(120) NULL,
    password NVARCHAR(255) NOT NULL,
    avatar NVARCHAR(500) NULL,
    roleid INT NOT NULL DEFAULT 5,
    role_id BIGINT NULL REFERENCES roles(id),
    phone NVARCHAR(20) NULL,
    createdDate DATE NULL,
    created_at DATETIME2 NULL DEFAULT SYSDATETIME(),
    status INT NOT NULL DEFAULT 1
);
GO

IF OBJECT_ID(N'Category', N'U') IS NULL
CREATE TABLE Category (
    cate_id INT IDENTITY(1,1) PRIMARY KEY,
    cate_name NVARCHAR(255) NOT NULL,
    icons NVARCHAR(255) NULL
);
GO

IF OBJECT_ID(N'products', N'U') IS NULL
CREATE TABLE products (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    name NVARCHAR(200) NOT NULL,
    description NVARCHAR(2000) NULL,
    price DECIMAL(15, 2) NOT NULL DEFAULT 0,
    quantity INT NOT NULL DEFAULT 0,
    images NVARCHAR(500) NULL,
    status INT NOT NULL DEFAULT 1,
    created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
    user_id INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category_id INT NULL REFERENCES Category(cate_id) ON DELETE SET NULL
);
GO
