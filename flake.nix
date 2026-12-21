{
  description = "app-suite Android development environment";

  inputs.nixpkgs.url = "github:NixOS/nixpkgs/nixos-26.05";

  outputs = { self, nixpkgs }:
    let
      system = "x86_64-linux";
      pkgs = import nixpkgs {
        inherit system;
        config = {
          allowUnfree = true; # Android SDK only; no host configuration change.
          android_sdk.accept_license = true;
        };
      };
      android = pkgs.androidenv.composeAndroidPackages {
        platformVersions = [ "35" "36" ];
        buildToolsVersions = [ "35.0.0" ];
        includeEmulator = true;
        includeSystemImages = true;
        systemImageTypes = [ "default" ]; # Offline AOSP test images, no Play services.
        abiVersions = [ "x86_64" ];
        includeCmake = false;
        includeNDK = false;
      };
      sdk = "${android.androidsdk}/libexec/android-sdk";
    in
    {
      devShells.${system} = let
        androidShell = pkgs.mkShell {
          packages = [ pkgs.jdk17 android.androidsdk ];
          JAVA_HOME = "${pkgs.jdk17}";
          ANDROID_HOME = sdk;
          ANDROID_SDK_ROOT = sdk;
          # NixOS cannot execute AGP's Maven aapt2 directly.
          GRADLE_OPTS = "-Dorg.gradle.project.android.aapt2FromMavenOverride=${sdk}/build-tools/35.0.0/aapt2 -Dorg.gradle.daemon=false";
        };
      in {
        android = androidShell;
        default = androidShell;
      };
    };
}
