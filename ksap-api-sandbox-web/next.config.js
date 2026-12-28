const nextConfig = {
  poweredByHeader: false,
  devIndicators: false,
  allowedDevOrigins: ["127.0.0.1", "localhost"],
  transpilePackages: ["primereact"],
  async rewrites() {
    return [
      {
        source: "/api/sandbox/:path*",
        destination: "http://127.0.0.1:8099/api/sandbox/:path*"
      },
      {
        source: "/actuator/:path*",
        destination: "http://127.0.0.1:8099/actuator/:path*"
      }
    ];
  }
};

module.exports = nextConfig;
