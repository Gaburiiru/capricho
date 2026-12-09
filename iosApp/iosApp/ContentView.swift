import UIKit
import SwiftUI
import Shared

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Self.Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
            // Invitación a un grupo compartido: capricho://join?c=CODIGO (sin verificar en iOS)
            .onOpenURL { url in InviteInbox.shared.offer(uri: url.absoluteString) }
    }
}