using VideoA = VideoFlix.PlataformaA.Video;
using VideoB = VideoFlix.PlataformaB.Video;

VideoA videoDaPlataformaA = new VideoA();
VideoB videoDaPlataformaB = new VideoB();

Console.WriteLine(videoDaPlataformaA.GetType().FullName);
Console.WriteLine(videoDaPlataformaB.GetType().FullName);
